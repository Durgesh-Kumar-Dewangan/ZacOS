package com.example.linux

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.database.LinuxConfigEntity
import com.example.database.ZacOsDirectories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class LinuxCapabilities(
    val isArm64: Boolean,
    val primaryAbi: String,
    val hasProotBinary: Boolean,
    val hasRootfs: Boolean,
    val rootfsSizeBytes: Long
)

object LinuxEnvironmentManager {

    fun inspectCapabilities(context: Context, config: LinuxConfigEntity?): LinuxCapabilities {
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val isArm64 = Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }
        val nativeLibDir = File(context.applicationInfo.nativeLibraryDir)
        val prootFile = File(nativeLibDir, "libproot.so")
        val rootfsDir = File(config?.rootfsPath ?: File(ZacOsDirectories.linuxDir(context), "debian-arm64-rootfs").absolutePath)
        val hasRootfs = rootfsDir.exists() && (File(rootfsDir, "etc/debian_version").exists() || (rootfsDir.listFiles()?.isNotEmpty() == true))
        val rootfsSize = if (rootfsDir.exists()) rootfsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L

        return LinuxCapabilities(
            isArm64 = isArm64,
            primaryAbi = primaryAbi,
            hasProotBinary = prootFile.exists() && prootFile.canExecute(),
            hasRootfs = hasRootfs,
            rootfsSizeBytes = rootfsSize
        )
    }

    fun initializeWorkspaceSkeleton(context: Context, config: LinuxConfigEntity): LinuxConfigEntity {
        runCatching {
            val rootfs = File(config.rootfsPath).apply { mkdirs() }
            val home = File(config.homePath).apply { mkdirs() }
            File(rootfs, "etc").mkdirs()
            File(rootfs, "usr/bin").mkdirs()
            File(rootfs, "etc/zacos-debian-profile").writeText(
                "DISTRO=${config.distro}\nARCH=${config.arch}\nDESKTOP=${config.desktopEnv}\nMODE=PROOT_USERSPACE\n"
            )
            File(home, ".bashrc").apply {
                if (!exists()) {
                    writeText("export HOME=${home.absolutePath}\nexport TERM=xterm-256color\n# ZacOS Debian ARM64 Userspace\n")
                }
            }
        }
        return config.copy(
            status = if (inspectCapabilities(context, config).hasProotBinary) "Ready (PRoot Binary Present)" else "Skeleton Ready (PRoot Binary Needed)"
        )
    }

    fun startSessionService(context: Context) {
        val intent = Intent(context, LinuxSessionService::class.java)
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    fun stopSessionService(context: Context) {
        runCatching {
            context.startService(Intent(context, LinuxSessionService::class.java).apply {
                action = LinuxSessionService.ACTION_STOP
            })
        }
    }

    suspend fun runShellCommand(
        context: Context,
        config: LinuxConfigEntity?,
        command: String
    ): String = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isBlank()) return@withContext ""
        val homeDir = File(config?.homePath ?: ZacOsDirectories.linuxHomeDir(context).absolutePath).apply { mkdirs() }
        val caps = inspectCapabilities(context, config)

        if (trimmed == "zacos-status") {
            return@withContext buildString {
                appendLine("Debian Target: ${config?.distro ?: "Debian 12"} (${config?.arch ?: "arm64"})")
                appendLine("Device ABI: ${caps.primaryAbi} (arm64=${caps.isArm64})")
                appendLine("PRoot Engine: ${if (caps.hasProotBinary) "Installed" else "Not bundled in APK"}")
                appendLine("Rootfs Ready: ${caps.hasRootfs} (${caps.rootfsSizeBytes} bytes)")
                appendLine("Home Dir: ${homeDir.absolutePath}")
                appendLine("Note: Non-root Android userspace (not a full Linux kernel boot).")
            }
        }

        // Execute safe real local shell process scoped to ZacOS Linux home directory with timeout protection
        try {
            val pb = ProcessBuilder("/system/bin/sh", "-c", trimmed)
            pb.directory(homeDir)
            pb.environment()["HOME"] = homeDir.absolutePath
            pb.environment()["TERM"] = "xterm-256color"
            pb.environment()["ZACOS_DISTRO"] = config?.distro ?: "Debian-ARM64"
            pb.redirectErrorStream(true)
            val proc = pb.start()
            val finished = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                proc.waitFor(8, TimeUnit.SECONDS)
            } else {
                val deadline = System.currentTimeMillis() + 8000L
                while (System.currentTimeMillis() < deadline) {
                    val exited = runCatching { proc.exitValue(); true }.getOrDefault(false)
                    if (exited) break
                    Thread.sleep(50L)
                }
                runCatching { proc.exitValue(); true }.getOrDefault(false)
            }
            if (!finished) {
                proc.destroy()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) proc.destroyForcibly()
                val partial = runCatching { proc.inputStream.bufferedReader().readText().take(4000) }.getOrDefault("")
                return@withContext if (partial.isBlank()) "[timed out after 8s]" else "$partial\n[timed out after 8s]"
            }
            val output = runCatching { proc.inputStream.bufferedReader().readText().take(8000) }.getOrDefault("")
            val exitCode = proc.exitValue()
            if (output.isBlank()) "[exit $exitCode]" else "$output\n[exit $exitCode]"
        } catch (t: Throwable) {
            "Shell execution error: ${t.message}"
        }
    }
}
