package com.example.filemanager

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.common.ZacAppIconVisual
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacLimeBarMetric
import com.example.common.ZacMiniAppGlyph
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.FileBookmarkEntity
import com.example.database.ZacOsDirectories
import com.example.monitoring.SystemTelemetry
import com.example.security.CryptoEngine
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBlue
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacDarkOnAccent
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import com.example.ui.theme.ZacWhitePill
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ExplorerScreen(
    initialPath: String,
    initialDualPane: Boolean,
    bookmarks: List<FileBookmarkEntity>,
    onOpenPreview: (String) -> Unit,
    onOpenSearch: (String) -> Unit,
    onEncryptToVault: (File) -> Unit,
    onAddBookmark: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val roots = remember { FileManagerEngine.getStandardRoots(context) }
    val telemetry = remember { SystemTelemetry.collect(context) }

    val startDir = remember(initialPath) {
        if (initialPath.isNotBlank() && File(initialPath).exists()) File(initialPath)
        else ZacOsDirectories.rootDir(context)
    }

    val tabs = remember { mutableStateListOf(startDir) }
    var activeTab by remember { mutableIntStateOf(0) }
    var dualPane by remember { mutableStateOf(initialDualPane) }
    var secondaryDir by remember { mutableStateOf(ZacOsDirectories.documentsDir(context)) }
    var gridMode by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clipboardSource by remember { mutableStateOf<Pair<List<File>, Boolean>?>(null) }
    var statusBanner by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    val currentDir = tabs.getOrElse(activeTab) { startDir }
    val items = remember(currentDir.absolutePath, refreshTrigger) { FileManagerEngine.listDirectory(currentDir) }
    val secondaryItems = remember(secondaryDir.absolutePath, refreshTrigger, dualPane) {
        if (dualPane) FileManagerEngine.listDirectory(secondaryDir) else emptyList()
    }

    val safImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val imported = FileManagerEngine.importSafDocument(context, uri, currentDir)
            statusBanner = if (imported != null) "Imported ${imported.name} via SAF" else "Import failed"
            refreshTrigger++
        }
    }

    val safTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            onAddBookmark("SAF Folder", uri.toString())
            statusBanner = "Saved SAF folder bookmark"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        // Header matching Image 3 (Study Library top bar with Search, New Folder, Grid, Import White Pill)
        ZacScreenHeader(
            title = if (dualPane) "Dual-Pane Files" else "File Library",
            subtitle = "Explorer / ${currentDir.name}",
            onBack = onBack
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ZacCircleIconButton(Icons.Rounded.Search, "Search Files", { onOpenSearch("") }, size = 38.dp, iconSize = 18.dp)
                ZacCircleIconButton(Icons.Rounded.CreateNewFolder, "New Folder", { showNewFolderDialog = true }, size = 38.dp, iconSize = 18.dp)
                ZacCircleIconButton(
                    icon = if (gridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle View",
                    onClick = { gridMode = !gridMode },
                    size = 38.dp,
                    iconSize = 18.dp
                )
                Surface(
                    color = ZacWhitePill,
                    shape = CircleShape,
                    modifier = Modifier.clickable { safImportLauncher.launch(arrayOf("*/*")) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = ZacDarkOnAccent, modifier = Modifier.size(16.dp))
                        Text("Import", style = MaterialTheme.typography.labelLarge, color = ZacDarkOnAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Library / Storage Overview Card (matching Image 3 Study Overview + Screenshot_20261214-105531 Storage bar)
        val totalStorage = telemetry.totalStorageGb.coerceAtLeast(0.1f)
        val usedStorage = (totalStorage - telemetry.freeStorageGb).coerceAtLeast(0f)
        val usedFraction = (usedStorage / totalStorage).coerceIn(0.08f, 1f)
        val folderCount = items.count { it.isDirectory }
        val fileCount = items.size - folderCount

        ZacPanelCard(
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Directory Overview", style = MaterialTheme.typography.titleMedium, color = ZacTextPrimary)
                    Text(
                        "${currentDir.absolutePath}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZacTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ZacLime)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        "$fileCount Files • $folderCount Dirs",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZacDarkOnAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            ZacLimeBarMetric(
                label = "Storage Used",
                valueLabel = "${(usedFraction * 100).toInt()}% • ${String.format("%.1f GB", telemetry.freeStorageGb)} free",
                fraction = usedFraction
            )
        }

        // Folder Roots & SAF Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(roots) { (label, dir) ->
                ZacCapsuleChip(
                    label = label,
                    selected = currentDir.absolutePath == dir.absolutePath,
                    onClick = {
                        tabs[activeTab] = dir
                        selectedPaths = emptySet()
                    }
                )
            }
            item {
                ZacCapsuleChip(
                    label = if (dualPane) "Single Pane" else "Dual Pane",
                    selected = dualPane,
                    selectedBg = ZacLime,
                    selectedText = ZacDarkOnAccent,
                    onClick = { dualPane = !dualPane }
                )
            }
            item {
                ZacCapsuleChip(
                    label = "+ Pick Folder",
                    selected = false,
                    onClick = { safTreeLauncher.launch(null) }
                )
            }
        }

        // Tab Bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(tabs.size) { idx ->
                val tabDir = tabs[idx]
                ZacCapsuleChip(
                    label = "Tab ${idx + 1}: ${tabDir.name}",
                    selected = idx == activeTab,
                    onClick = { activeTab = idx }
                )
            }
            item {
                ZacCircleIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "New Tab",
                    onClick = {
                        tabs.add(ZacOsDirectories.documentsDir(context))
                        activeTab = tabs.lastIndex
                    },
                    size = 34.dp,
                    iconSize = 18.dp,
                    tint = ZacLime
                )
            }
        }

        // Action Bar (Up, Batch Copy/Move/Zip/Delete, Paste)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentDir.parentFile != null && currentDir.absolutePath != ZacOsDirectories.rootDir(context).absolutePath) {
                ZacCapsuleChip(
                    label = "↑ Up",
                    selected = false,
                    onClick = {
                        currentDir.parentFile?.let { tabs[activeTab] = it }
                        selectedPaths = emptySet()
                    }
                )
            }
            if (selectedPaths.isNotEmpty()) {
                val chosen = items.filter { it.path in selectedPaths }.map { it.file }
                ZacCircleIconButton(Icons.Rounded.ContentCopy, "Copy", {
                    clipboardSource = chosen to false
                    statusBanner = "${chosen.size} item(s) copied"
                }, size = 34.dp, iconSize = 16.dp, tint = ZacLime)
                ZacCircleIconButton(Icons.AutoMirrored.Rounded.DriveFileMove, "Move", {
                    clipboardSource = chosen to true
                    statusBanner = "${chosen.size} item(s) ready to move"
                }, size = 34.dp, iconSize = 16.dp, tint = ZacAmber)
                ZacCircleIconButton(Icons.Rounded.Archive, "Create ZIP", {
                    val zipOut = File(currentDir, "archive_${System.currentTimeMillis() % 10000}.zip")
                    FileManagerEngine.createZip(chosen, zipOut)
                    selectedPaths = emptySet()
                    statusBanner = "Created ${zipOut.name}"
                    refreshTrigger++
                }, size = 34.dp, iconSize = 16.dp, tint = ZacViolet)
                ZacCircleIconButton(Icons.Rounded.Delete, "Trash", {
                    chosen.forEach { FileManagerEngine.moveToTrash(context, it) }
                    selectedPaths = emptySet()
                    statusBanner = "Moved ${chosen.size} item(s) to Trash"
                    refreshTrigger++
                }, size = 34.dp, iconSize = 16.dp, tint = ZacCrimson)
            }
            clipboardSource?.let { (files, isMove) ->
                Button(
                    onClick = {
                        files.forEach { src ->
                            if (isMove) FileManagerEngine.moveFileOrDir(src, currentDir)
                            else FileManagerEngine.copyFileOrDir(src, currentDir)
                        }
                        clipboardSource = null
                        statusBanner = "Completed ${if (isMove) "move" else "copy"}"
                        refreshTrigger++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZacLime, contentColor = ZacDarkOnAccent),
                    shape = CircleShape
                ) { Text("Paste (${files.size})", fontWeight = FontWeight.Bold) }
            }
            if (statusBanner.isNotBlank()) {
                Text(statusBanner, style = MaterialTheme.typography.labelSmall, color = ZacLime, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                ExplorerPaneList(
                    items = items,
                    gridMode = gridMode,
                    selectedPaths = selectedPaths,
                    isTrash = currentDir.absolutePath == ZacOsDirectories.trashDir(context).absolutePath,
                    onToggleSelect = { path ->
                        selectedPaths = if (path in selectedPaths) selectedPaths - path else selectedPaths + path
                    },
                    onOpenItem = { item ->
                        if (item.isDirectory) {
                            tabs[activeTab] = item.file
                            selectedPaths = emptySet()
                        } else {
                            onOpenPreview(item.path)
                        }
                    },
                    onRename = { file ->
                        renameTarget = file
                        renameDraft = file.name
                    },
                    onExtractZip = { zip ->
                        val count = FileManagerEngine.extractZip(zip, File(currentDir, zip.nameWithoutExtension))
                        statusBanner = "Extracted $count file(s)"
                        refreshTrigger++
                    },
                    onEncryptVault = { f ->
                        onEncryptToVault(f)
                        statusBanner = "Encrypted ${f.name} to AES Vault"
                    },
                    onRestoreTrash = { f ->
                        FileManagerEngine.restoreFromTrash(context, f)
                        statusBanner = "Restored ${f.name} to Documents"
                        refreshTrigger++
                    },
                    onTransferOtherPane = if (dualPane) { f ->
                        FileManagerEngine.copyFileOrDir(f, secondaryDir)
                        statusBanner = "Copied ${f.name} -> ${secondaryDir.name}"
                        refreshTrigger++
                    } else null
                )
            }

            if (dualPane) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ZacSurface.copy(alpha = 0.72f))
                        .border(1.dp, ZacLime.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Pane 2: ${secondaryDir.name}", style = MaterialTheme.typography.labelLarge, color = ZacLime)
                        if (secondaryDir.parentFile != null) {
                            TextButton(onClick = { secondaryDir.parentFile?.let { secondaryDir = it } }) { Text("Up") }
                        }
                    }
                    ExplorerPaneList(
                        items = secondaryItems,
                        gridMode = false,
                        selectedPaths = emptySet(),
                        isTrash = false,
                        onToggleSelect = {},
                        onOpenItem = { item ->
                            if (item.isDirectory) secondaryDir = item.file else onOpenPreview(item.path)
                        },
                        onRename = {},
                        onExtractZip = {},
                        onEncryptVault = onEncryptToVault,
                        onRestoreTrash = {},
                        onTransferOtherPane = { f ->
                            FileManagerEngine.copyFileOrDir(f, currentDir)
                            statusBanner = "Copied ${f.name} -> ${currentDir.name}"
                            refreshTrigger++
                        }
                    )
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = newFolderName.trim().replace("/", "_")
                    if (clean.isNotBlank()) {
                        File(currentDir, clean).mkdirs()
                        refreshTrigger++
                    }
                    newFolderName = ""
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename ${target.name}") },
            text = {
                OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    runCatching { FileManagerEngine.renameFile(target, renameDraft) }
                    renameTarget = null
                    refreshTrigger++
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ExplorerPaneList(
    items: List<ZacFileItem>,
    gridMode: Boolean,
    selectedPaths: Set<String>,
    isTrash: Boolean,
    onToggleSelect: (String) -> Unit,
    onOpenItem: (ZacFileItem) -> Unit,
    onRename: (File) -> Unit,
    onExtractZip: (File) -> Unit,
    onEncryptVault: (File) -> Unit,
    onRestoreTrash: (File) -> Unit,
    onTransferOtherPane: ((File) -> Unit)?
) {
    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Directory is empty", color = ZacTextSecondary)
        }
        return
    }
    if (gridMode) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(116.dp),
            contentPadding = PaddingValues(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items, key = { it.path }) { item ->
                ZacPanelCard(cornerRadius = 18.dp, onClick = { onOpenItem(item) }) {
                    ZacMiniAppGlyph(
                        icon = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                        visual = if (item.isDirectory) {
                            ZacAppIconVisual(Color(0xFFFFC83B), Color(0xFFCC7D00), ZacDarkOnAccent)
                        } else {
                            ZacAppIconVisual(Color(0xFF3DA9FF), Color(0xFF165CE6))
                        },
                        tileSize = 38.dp,
                        glyphSize = 20.dp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(item.name, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.path }) { item ->
                val selected = item.path in selectedPaths
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) ZacLime.copy(alpha = 0.12f) else ZacSurface)
                        .border(1.dp, if (selected) ZacLime else ZacBorder, RoundedCornerShape(18.dp))
                        .clickable { onOpenItem(item) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleSelect(item.path) }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (selected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = "Select",
                            tint = if (selected) ZacLime else ZacTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    ZacMiniAppGlyph(
                        icon = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                        visual = when {
                            item.isDirectory -> ZacAppIconVisual(Color(0xFFFFC83B), Color(0xFFCC7D00), ZacDarkOnAccent)
                            item.extension == "zip" -> ZacAppIconVisual(Color(0xFF9B5CFF), Color(0xFF602EE0))
                            item.extension == "pdf" -> ZacAppIconVisual(Color(0xFFFF5E62), Color(0xFFC72137))
                            else -> ZacAppIconVisual(Color(0xFF3DA9FF), Color(0xFF165CE6))
                        },
                        tileSize = 40.dp,
                        glyphSize = 20.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (item.isDirectory) "Folder" else "${SystemTelemetry.formatBytes(item.sizeBytes)} • ${item.extension.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZacTextSecondary
                        )
                    }
                    if (isTrash) {
                        ZacCircleIconButton(Icons.Rounded.RestoreFromTrash, "Restore", { onRestoreTrash(item.file) }, size = 32.dp, iconSize = 16.dp, tint = ZacLime)
                    } else if (!item.isDirectory) {
                        if (item.extension == "zip") {
                            ZacCapsuleChip(label = "Unzip", selected = true, selectedBg = ZacLime, selectedText = ZacDarkOnAccent, onClick = { onExtractZip(item.file) })
                            Spacer(Modifier.width(4.dp))
                        }
                        if (onTransferOtherPane != null) {
                            TextButton(onClick = { onTransferOtherPane(item.file) }) { Text("Send→", color = ZacLime) }
                        }
                        ZacCircleIconButton(Icons.Rounded.Lock, "Encrypt to Vault", { onEncryptVault(item.file) }, size = 32.dp, iconSize = 15.dp, tint = ZacAmber)
                    }
                    Spacer(Modifier.width(4.dp))
                    ZacCircleIconButton(Icons.Rounded.MoreVert, "Rename", { onRename(item.file) }, size = 32.dp, iconSize = 16.dp)
                }
            }
        }
    }
}

@Composable
fun SearchResultsScreen(
    initialQuery: String,
    onOpenPreview: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf(initialQuery) }
    var activeFilter by remember { mutableStateOf("ALL") }
    var searchContent by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<ZacFileItem>>(emptyList()) }
    var duplicateGroups by remember { mutableStateOf<List<List<ZacFileItem>>>(emptyList()) }

    val filters = listOf("ALL", "IMAGES", "VIDEOS", "AUDIO", "PDF", "DOCS", "ZIP", "APK", "ISO", "CODE", "LARGE")

    LaunchedEffect(query, activeFilter, searchContent) {
        val roots = FileManagerEngine.getStandardRoots(context).map { it.second }.distinctBy { it.absolutePath }
        results = FileManagerEngine.searchFiles(roots, query, activeFilter, searchContent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Explorer Search", subtitle = "Search / ${results.size} matches", onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search filename, extension, or path") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZacTextSecondary) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { f ->
                ZacCapsuleChip(label = f, selected = activeFilter == f, onClick = { activeFilter = f })
            }
        }
        val scope = rememberCoroutineScope()
        Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZacCapsuleChip(label = "Text Content Search", selected = searchContent, selectedBg = ZacLime, selectedText = ZacDarkOnAccent, onClick = { searchContent = !searchContent })
            ZacCapsuleChip(label = "Duplicates (${duplicateGroups.size})", selected = false, onClick = {
                scope.launch {
                    duplicateGroups = FileManagerEngine.findDuplicateCandidates(ZacOsDirectories.rootDir(context))
                }
            })
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(results, key = { it.path }) { item ->
                ZacPanelCard(cornerRadius = 18.dp, onClick = { if (!item.isDirectory) onOpenPreview(item.path) }) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                    Text(item.path, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun FilePreviewScreen(
    filePath: String,
    onEncryptToVault: (File) -> Unit,
    onOpenInImageEditor: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val file = remember(filePath) { File(filePath) }
    val ext = file.extension.lowercase()
    var sha256 by remember { mutableStateOf("Computing...") }
    var md5 by remember { mutableStateOf("Computing...") }
    var editableText by remember { mutableStateOf("") }
    var saveNote by remember { mutableStateOf("") }
    var extraInfo by remember { mutableStateOf("") }

    LaunchedEffect(filePath) {
        if (file.exists() && file.isFile) {
            sha256 = runCatching { CryptoEngine.computeDigest(file, "SHA-256") }.getOrDefault("Unavailable")
            md5 = runCatching { CryptoEngine.computeDigest(file, "MD5") }.getOrDefault("Unavailable")
            if (ext in setOf("txt", "md", "kt", "java", "sh", "json", "xml", "csv", "log")) {
                editableText = runCatching { file.readText().take(20000) }.getOrDefault("")
            }
            extraInfo = when (ext) {
                "iso" -> {
                    val m = FileManagerEngine.inspectIsoMetadata(file)
                    "Volume: ${m.volumeId}\nArch: ${m.arch}\nOS: ${m.osFamily}\n${m.compatibilityNote}"
                }
                "apk" -> FileManagerEngine.inspectApkInfo(context, file)
                "mp3", "wav", "m4a", "mp4", "mkv", "webm" -> FileManagerEngine.inspectMediaMetadata(file)
                else -> ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = file.name,
            subtitle = if (file.exists()) "Preview / ${SystemTelemetry.formatBytes(file.length())}" else "File missing",
            onBack = onBack
        ) {
            if (file.exists()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ZacCircleIconButton(Icons.Rounded.Share, "Share", { FileManagerEngine.shareFile(context, file) }, size = 38.dp, iconSize = 18.dp, tint = ZacLime)
                    ZacCircleIconButton(Icons.Rounded.Lock, "Vault", { onEncryptToVault(file) }, size = 38.dp, iconSize = 18.dp, tint = ZacAmber)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (ext in setOf("png", "jpg", "jpeg", "webp")) {
                AsyncImage(
                    model = file,
                    contentDescription = file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp))
                )
                Button(onClick = { onOpenInImageEditor(file.absolutePath) }, modifier = Modifier.fillMaxWidth(), shape = CircleShape) {
                    Text("Open in Screenshot & Image Editor")
                }
            } else if (ext == "pdf") {
                val (bmp, pages) = remember(filePath) { FileManagerEngine.renderPdfFirstPage(file) }
                Text("PDF Document ($pages page(s))", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                bmp?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "PDF Page 1",
                        modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(14.dp))
                    )
                }
            } else if (editableText.isNotEmpty() || ext in setOf("txt", "md", "kt", "sh", "json")) {
                OutlinedTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().height(280.dp)
                )
                Button(
                    onClick = {
                        saveNote = runCatching {
                            file.writeText(editableText)
                            "Saved ${file.length()} bytes"
                        }.getOrElse { "Cannot write file: ${it.message}" }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZacLime, contentColor = ZacDarkOnAccent),
                    shape = CircleShape
                ) { Text("Save File Edits", fontWeight = FontWeight.Bold) }
                if (saveNote.isNotBlank()) Text(saveNote, color = ZacLime)
            }

            if (extraInfo.isNotBlank()) {
                ZacPanelCard {
                    Text("Inspector Metadata", style = MaterialTheme.typography.titleSmall, color = ZacViolet)
                    Spacer(Modifier.height(4.dp))
                    Text(extraInfo, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                }
            }

            ZacPanelCard {
                Text("Checksums & Path", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                Spacer(Modifier.height(6.dp))
                Text("Path: ${file.absolutePath}", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                Text("SHA-256: $sha256", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                Text("MD5: $md5", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
            }
        }
    }
}
