package com.example.virtualization

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.IsoImageEntity
import com.example.database.VmConfigEntity
import com.example.database.ZacOsDirectories
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun IsoLibraryScreen(
    isos: List<IsoImageEntity>,
    onAddIso: (IsoImageEntity) -> Unit,
    onDeleteIso: (String) -> Unit,
    onCreateVmFromIso: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMsg by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val iso = VmEngineManager.importIsoFromUri(context, uri)
                if (iso != null) {
                    onAddIso(iso)
                    statusMsg = "Imported ${iso.name} (${iso.arch})"
                } else {
                    statusMsg = "Failed to import ISO"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("ISO Library", subtitle = "${isos.size} registered OS images", onBack = onBack) {
            Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Import ISO") }
        }
        if (statusMsg.isNotBlank()) {
            Text(statusMsg, color = ZacEmerald, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ZacPanelCard(borderColor = ZacCyan.copy(alpha = 0.45f)) {
                    Text("Guest Priority & Compatibility", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
                    Text(
                        "1. Debian ARM64 • 2. ARM64 Linux • 3. Lightweight Live Linux • 4. x86_64 Emulated • 5. Experimental Android Guest. Non-rooted ARM64 devices use software TCG emulation without KVM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                }
            }
            if (isos.isEmpty()) {
                item {
                    ZacPanelCard {
                        Text("No ISO files imported yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap Import ISO to select an .iso image from storage via SAF, or place images in ZacOS/ISOs.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    }
                }
            }
            items(isos, key = { it.id }) { iso ->
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(iso.name, style = MaterialTheme.typography.titleSmall)
                                ZacStatusBadge(iso.arch.uppercase(), if (iso.isCompatible) ZacEmerald else ZacAmber)
                            }
                            Text("${iso.osFamily} • Vol: ${iso.volumeId} • ${SystemTelemetry.formatBytes(iso.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                            Text(iso.compatibilityNote, style = MaterialTheme.typography.labelSmall, color = ZacCyan)
                        }
                        IconButton(onClick = { onDeleteIso(iso.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove ISO", tint = ZacCrimson)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onCreateVmFromIso, modifier = Modifier.fillMaxWidth()) {
                        Text("Create VM with this Image")
                    }
                }
            }
        }
    }
}

@Composable
fun VmDashboardScreen(
    vms: List<VmConfigEntity>,
    onCreateVm: () -> Unit,
    onOpenConsole: (String) -> Unit,
    onDeleteVm: (String) -> Unit,
    onOpenIsoLibrary: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sessions by VmEngineManager.sessions.collectAsState()

    Scaffold(
        containerColor = ZacBgPrimary,
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateVm, containerColor = ZacCyan, contentColor = ZacBgPrimary) {
                Icon(Icons.Default.Add, contentDescription = "Create VM")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).safeDrawingPadding()) {
            ZacScreenHeader("ZacOS Virtual Machine", subtitle = "Separate from Debian PRoot Userspace", onBack = onBack) {
                OutlinedButton(onClick = onOpenIsoLibrary) { Text("ISO Library") }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    ZacPanelCard(borderColor = ZacAmber.copy(alpha = 0.5f)) {
                        Text("Hardware & Emulation Transparency", style = MaterialTheme.typography.titleSmall, color = ZacAmber)
                        Text(
                            "Hardware KVM acceleration is unavailable on non-rooted Android 10 (Mi A2). VMs only show Running when a genuine QEMU process reports active execution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZacTextSecondary
                        )
                    }
                }
                if (vms.isEmpty()) {
                    item {
                        ZacPanelCard(onClick = onCreateVm) {
                            Text("No Virtual Machines Configured", style = MaterialTheme.typography.titleMedium)
                            Text("Tap + to create a virtual machine with custom RAM, CPU cores, virtual disk, and ISO boot image.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                    }
                }
                items(vms, key = { it.id }) { vm ->
                    val rt = sessions[vm.id]
                    val running = rt?.isRunning == true
                    ZacPanelCard(onClick = { onOpenConsole(vm.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(vm.name, style = MaterialTheme.typography.titleMedium)
                                    ZacStatusBadge(
                                        if (running) "RUNNING" else (rt?.engineStatus ?: vm.status),
                                        if (running) ZacEmerald else ZacViolet
                                    )
                                }
                                Text("${vm.arch} • ${vm.ramMb} MB RAM • ${vm.cpuCores} Cores • ${vm.diskSizeGb} GB disk", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                            }
                            IconButton(onClick = {
                                if (running) VmEngineManager.stopVm(vm.id)
                                else VmEngineManager.startVm(context, vm)
                            }) {
                                Icon(
                                    imageVector = if (running) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (running) "Stop VM" else "Start VM",
                                    tint = if (running) ZacCrimson else ZacEmerald
                                )
                            }
                            IconButton(onClick = { onDeleteVm(vm.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete VM", tint = ZacCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VmCreationScreen(
    isos: List<IsoImageEntity>,
    onSaveVm: (VmConfigEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("Debian ARM64 VM") }
    var selectedIsoId by remember { mutableStateOf(isos.firstOrNull()?.id ?: "") }
    var arch by remember { mutableStateOf(isos.firstOrNull()?.arch ?: "arm64") }
    var ramMb by remember { mutableIntStateOf(1024) }
    var cpuCores by remember { mutableIntStateOf(2) }
    var diskGb by remember { mutableIntStateOf(8) }
    var bootOrder by remember { mutableStateOf("cd,disk") }
    var resolution by remember { mutableStateOf("1280x720") }
    var networkMode by remember { mutableStateOf("user-nat") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Create Virtual Machine", onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("VM Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            ZacPanelCard {
                Text("Guest Architecture", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("arm64", "x86_64", "x86").forEach { a ->
                        FilterChip(selected = arch == a, onClick = { arch = a }, label = { Text(a) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("RAM Allocation: $ramMb MB", style = MaterialTheme.typography.titleSmall)
                Slider(value = ramMb.toFloat(), onValueChange = { ramMb = (it.toInt() / 256) * 256 }, valueRange = 512f..3072f)
                Text("CPU Cores: $cpuCores", style = MaterialTheme.typography.titleSmall)
                Slider(value = cpuCores.toFloat(), onValueChange = { cpuCores = it.toInt().coerceIn(1, 4) }, valueRange = 1f..4f)
                Text("Virtual Disk Size: $diskGb GB", style = MaterialTheme.typography.titleSmall)
                Slider(value = diskGb.toFloat(), onValueChange = { diskGb = it.toInt().coerceIn(2, 32) }, valueRange = 2f..32f)
            }

            ZacPanelCard {
                Text("Boot ISO Image", style = MaterialTheme.typography.titleSmall)
                if (isos.isEmpty()) {
                    Text("No ISOs imported yet (VM will boot from virtual disk).", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                } else {
                    isos.forEach { iso ->
                        FilterChip(
                            selected = selectedIsoId == iso.id,
                            onClick = { selectedIsoId = iso.id; arch = iso.arch },
                            label = { Text("${iso.name} (${iso.arch})") }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Network Mode", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("user-nat", "offline-isolated").forEach { nm ->
                        FilterChip(selected = networkMode == nm, onClick = { networkMode = nm }, label = { Text(nm) })
                    }
                }
            }

            Button(
                onClick = {
                    val diskFile = VmEngineManager.createVirtualDisk(context, name, diskGb)
                    val iso = isos.find { it.id == selectedIsoId }
                    onSaveVm(
                        VmConfigEntity(
                            id = UUID.randomUUID().toString(),
                            name = name.ifBlank { "ZacOS VM" },
                            isoId = iso?.id ?: "",
                            isoPath = iso?.filePath ?: "",
                            arch = arch,
                            ramMb = ramMb,
                            cpuCores = cpuCores,
                            diskPath = diskFile.absolutePath,
                            diskSizeGb = diskGb,
                            bootOrder = bootOrder,
                            resolution = resolution,
                            networkMode = networkMode,
                            sharedDir = ZacOsDirectories.documentsDir(context).absolutePath
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create VM & Allocate Disk") }
        }
    }
}

@Composable
fun VmConsoleScreen(
    vm: VmConfigEntity?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sessions by VmEngineManager.sessions.collectAsState()
    if (vm == null) {
        Column(modifier = Modifier.fillMaxSize().background(ZacBgPrimary).safeDrawingPadding()) {
            ZacScreenHeader("VM Console", onBack = onBack)
            Text("VM not found.", modifier = Modifier.padding(16.dp), color = ZacTextSecondary)
        }
        return
    }
    val rt = sessions[vm.id]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ZacScreenHeader(vm.name, subtitle = "${vm.arch} • ${rt?.engineStatus ?: vm.status}", onBack = onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { VmEngineManager.startVm(context, vm) }) { Text("Start") }
            OutlinedButton(onClick = { VmEngineManager.stopVm(vm.id) }) { Text("Stop", color = ZacCrimson) }
            OutlinedButton(onClick = { VmEngineManager.stopVm(vm.id); VmEngineManager.startVm(context, vm) }) { Text("Reset") }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ZacBgSecondary)
                .border(1.dp, ZacBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text("Virtual Disk: ${File(vm.diskPath).name} | Boot: ${vm.bootOrder} | Net: ${vm.networkMode}", style = MaterialTheme.typography.labelSmall, color = ZacCyan)
            }
            items(rt?.logs ?: listOf("Press Start to invoke QEMU virtualization engine for ${vm.arch}.")) { line ->
                Text(line, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = ZacEmerald)
            }
        }
    }
}
