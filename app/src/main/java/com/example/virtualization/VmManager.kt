package com.example.virtualization

import android.content.Context
import android.net.Uri
import android.os.Build
import com.example.database.IsoImageEntity
import com.example.database.VmConfigEntity
import com.example.database.ZacOsDirectories
import com.example.filemanager.FileManagerEngine
import com.example.security.CryptoEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID

data class VmRuntimeSession(
    val vmId: String,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val engineStatus: String,
    val logs: List<String>
)

object VmEngineManager {
    private val vmScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeProcesses = mutableMapOf<String, Process>()
    private val _sessions = MutableStateFlow<Map<String, VmRuntimeSession>>(emptyMap())
    val sessions = _sessions.asStateFlow()

    fun findQemuBinary(context: Context, arch: String): File? {
        val libDir = File(context.applicationInfo.nativeLibraryDir)
        val candidates = when (arch) {
            "x86_64" -> listOf("libqemu-system-x86_64.so", "qemu-system-x86_64")
            "x86" -> listOf("libqemu-system-i386.so", "qemu-system-i386")
            else -> listOf("libqemu-system-aarch64.so", "qemu-system-aarch64")
        }
        return candidates.map { File(libDir, it) }.firstOrNull { it.exists() && it.canExecute() }
    }

    fun isKvmAvailable(): Boolean {
        val kvm = File("/dev/kvm")
        return kvm.exists() && kvm.canRead() && kvm.canWrite()
    }

    suspend fun importIsoFromUri(context: Context, uri: Uri): IsoImageEntity? = withContext(Dispatchers.IO) {
        val target = FileManagerEngine.importSafDocument(context, uri, ZacOsDirectories.isoDir(context)) ?: return@withContext null
        registerIsoFile(target)
    }

    suspend fun registerIsoFile(file: File): IsoImageEntity = withContext(Dispatchers.IO) {
        val meta = FileManagerEngine.inspectIsoMetadata(file)
        val sha = runCatching { CryptoEngine.computeDigest(file, "SHA-256") }.getOrDefault("")
        IsoImageEntity(
            id = UUID.randomUUID().toString(),
            name = file.name,
            filePath = file.absolutePath,
            sizeBytes = file.length(),
            volumeId = meta.volumeId,
            arch = meta.arch,
            osFamily = meta.osFamily,
            sha256 = sha,
            isCompatible = meta.isCompatible,
            compatibilityNote = meta.compatibilityNote
        )
    }

    fun createVirtualDisk(context: Context, vmName: String, sizeGb: Int): File {
        val safe = vmName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "zacos_vm" }
        val disk = File(ZacOsDirectories.vmDisksDir(context), "${safe}_${System.currentTimeMillis() % 10000}.img")
        runCatching {
            // Create sparse virtual disk metadata file without wasting physical storage
            RandomAccessFile(disk, "rw").use { raf ->
                raf.setLength((sizeGb.coerceIn(1, 32).toLong()) * 1024L * 1024L)
            }
        }.onFailure {
            runCatching { if (!disk.exists()) disk.createNewFile() }
        }
        return disk
    }

    fun startVm(context: Context, vm: VmConfigEntity): VmRuntimeSession {
        val qemuBin = findQemuBinary(context, vm.arch)
        val kvm = isKvmAvailable()
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"

        if (qemuBin == null) {
            val session = VmRuntimeSession(
                vmId = vm.id,
                isRunning = false,
                isPaused = false,
                engineStatus = "QEMU binary not bundled for ${vm.arch}",
                logs = listOf(
                    "[ZacOS VM] Checked nativeLibraryDir for qemu-system-${vm.arch}: not found.",
                    "[ZacOS VM] Host ABI: $abi • /dev/kvm accessible: $kvm (non-rooted Android restricts KVM).",
                    "[ZacOS VM] VM configuration (${vm.ramMb} MB RAM, ${vm.cpuCores} vCPU, disk=${File(vm.diskPath).name}) persisted cleanly without simulating a fake running guest."
                )
            )
            _sessions.value = _sessions.value + (vm.id to session)
            return session
        }

        return try {
            val cmd = mutableListOf(
                qemuBin.absolutePath,
                "-m", vm.ramMb.toString(),
                "-smp", vm.cpuCores.toString(),
                "-drive", "file=${vm.diskPath},format=raw",
                "-nographic"
            )
            if (vm.isoPath.isNotBlank() && File(vm.isoPath).exists()) {
                cmd.addAll(listOf("-cdrom", vm.isoPath))
            }
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val alive = proc.isAlive
            if (alive) activeProcesses[vm.id] = proc
            val session = VmRuntimeSession(
                vmId = vm.id,
                isRunning = alive,
                isPaused = false,
                engineStatus = if (alive) "Running (TCG software emulation)" else "Exited",
                logs = listOf("[QEMU] Launched ${qemuBin.name} (pid alive=$alive)")
            )
            _sessions.value = _sessions.value + (vm.id to session)
            vmScope.launch {
                runCatching {
                    proc.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            val cur = _sessions.value[vm.id] ?: return@forEach
                            _sessions.value = _sessions.value + (vm.id to cur.copy(logs = (cur.logs + line).takeLast(150)))
                        }
                    }
                    val exitCode = proc.waitFor()
                    activeProcesses.remove(vm.id)
                    val cur = _sessions.value[vm.id]
                    if (cur != null) {
                        _sessions.value = _sessions.value + (vm.id to cur.copy(
                            isRunning = false,
                            engineStatus = "Exited ($exitCode)",
                            logs = (cur.logs + "[QEMU] Process exited with code $exitCode").takeLast(150)
                        ))
                    }
                }
            }
            session
        } catch (t: Throwable) {
            val session = VmRuntimeSession(
                vmId = vm.id,
                isRunning = false,
                isPaused = false,
                engineStatus = "Start failed: ${t.message}",
                logs = listOf("[Error] ${t.message}")
            )
            _sessions.value = _sessions.value + (vm.id to session)
            session
        }
    }

    fun stopVm(vmId: String) {
        activeProcesses.remove(vmId)?.destroy()
        val prev = _sessions.value[vmId]
        if (prev != null) {
            _sessions.value = _sessions.value + (vmId to prev.copy(
                isRunning = false,
                isPaused = false,
                engineStatus = "Stopped",
                logs = prev.logs + "[ZacOS VM] Guest terminated."
            ))
        }
    }

    fun stopAllVms() {
        activeProcesses.keys.toList().forEach { stopVm(it) }
    }
}
