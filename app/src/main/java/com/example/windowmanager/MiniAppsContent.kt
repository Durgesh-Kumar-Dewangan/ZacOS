package com.example.windowmanager

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.common.ZacStatusBadge
import com.example.database.ClipboardEntryEntity
import com.example.database.NoteEntity
import com.example.database.WindowSessionEntity
import com.example.database.ZacOsDirectories
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import java.io.File
import java.util.UUID

@Composable
fun MiniAppBody(
    window: WindowSessionEntity,
    notes: List<NoteEntity>,
    clipboardEntries: List<ClipboardEntryEntity>,
    allWindows: List<WindowSessionEntity>,
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddClipboard: (String, Boolean) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearSensitiveClipboard: () -> Unit,
    onRunCommand: (String) -> String,
    onOpenExplorer: () -> Unit,
    onUpdateWindowState: (WindowSessionEntity) -> Unit
) {
    when (window.appId) {
        "notes" -> ScratchpadNotesMiniApp(window.workspaceId, notes, onSaveNote, onDeleteNote)
        "clipboard" -> ClipboardHistoryMiniApp(
            workspaceId = window.workspaceId,
            entries = clipboardEntries,
            onAdd = onAddClipboard,
            onDelete = onDeleteClipboard,
            onClearSensitive = onClearSensitiveClipboard
        )
        "calculator" -> CalculatorMiniApp()
        "file_drop" -> QuickFileDropMiniApp(onOpenExplorer)
        "web_reader" -> SafeWebReaderMiniApp(
            initialUrl = window.statePayload.ifBlank { "https://developer.android.com" },
            onUrlChanged = { onUpdateWindowState(window.copy(statePayload = it)) }
        )
        "text_editor" -> TextCodeEditorMiniApp(window.statePayload) {
            onUpdateWindowState(window.copy(statePayload = it))
        }
        "unit_converter" -> UnitConverterMiniApp()
        "system_info" -> SystemInfoMiniApp()
        "task_inspector" -> TaskInspectorMiniApp(allWindows)
        "command_console" -> CommandConsoleMiniApp(onRunCommand)
        else -> ScratchpadNotesMiniApp(window.workspaceId, notes, onSaveNote, onDeleteNote)
    }
}

@Composable
private fun ScratchpadNotesMiniApp(
    workspaceId: String,
    notes: List<NoteEntity>,
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Note Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Scratchpad Content") },
            modifier = Modifier.fillMaxWidth().height(88.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (title.isNotBlank() || body.isNotBlank()) {
                        onSaveNote(
                            NoteEntity(
                                id = editingId ?: UUID.randomUUID().toString(),
                                workspaceId = workspaceId,
                                title = title.ifBlank { "Untitled Note" },
                                content = body,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        title = ""
                        body = ""
                        editingId = null
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (editingId == null) "Save" else "Update")
            }
            if (editingId != null) {
                OutlinedButton(onClick = { editingId = null; title = ""; body = "" }) { Text("New") }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(notes, key = { it.id }) { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZacBgPrimary)
                        .border(1.dp, ZacBorder, RoundedCornerShape(10.dp))
                        .clickable {
                            editingId = note.id
                            title = note.title
                            body = note.content
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(note.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(note.content, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onDeleteNote(note.id) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Note", tint = ZacCrimson, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardHistoryMiniApp(
    workspaceId: String,
    entries: List<ClipboardEntryEntity>,
    onAdd: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onClearSensitive: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    fun looksSensitive(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("token") || lower.contains("password") || lower.contains("secret") ||
            lower.contains("bearer ") || Regex("\\b\\d{13,19}\\b").containsMatchIn(text)
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Clip text ($workspaceId)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (draft.isNotBlank()) {
                    onAdd(draft, looksSensitive(draft))
                    draft = ""
                }
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Clip", tint = ZacCyan)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clipText = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                if (clipText.isNotBlank()) onAdd(clipText, looksSensitive(clipText))
            }) { Text("Import System Clip") }
            OutlinedButton(onClick = onClearSensitive) {
                Text("Purge Sensitive", color = ZacAmber)
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZacBgPrimary)
                        .border(1.dp, if (entry.isSensitive) ZacAmber else ZacBorder, RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.isSensitive) {
                        Icon(Icons.Default.Warning, contentDescription = "Sensitive clip", tint = ZacAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = entry.content,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("ZacOS Clip", entry.content))
                    }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = ZacCyan, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = { onDelete(entry.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ZacCrimson, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorMiniApp() {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }
    val keys = listOf(
        listOf("7", "8", "9", "/"),
        listOf("4", "5", "6", "*"),
        listOf("1", "2", "3", "-"),
        listOf("C", "0", ".", "+")
    )

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ZacBgPrimary)
                .border(1.dp, ZacBorder, RoundedCornerShape(10.dp))
                .padding(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(expr.ifBlank { "0" }, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
            Text(result, style = MaterialTheme.typography.headlineSmall, color = ZacCyan)
        }
        keys.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    OutlinedButton(
                        onClick = {
                            when (key) {
                                "C" -> { expr = ""; result = "0" }
                                else -> expr += key
                            }
                        },
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) { Text(key) }
                }
            }
        }
        Button(
            onClick = { result = evaluateBasicExpression(expr) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary)
        ) { Text("=") }
    }
}

fun evaluateBasicExpression(raw: String): String {
    return try {
        val clean = raw.replace(" ", "")
        if (clean.isBlank()) return "0"
        val tokens = Regex("(?<=[+\\-*/])|(?=[+\\-*/])").split(clean).filter { it.isNotEmpty() }
        var acc = tokens[0].toDouble()
        var i = 1
        while (i + 1 < tokens.size) {
            val op = tokens[i]
            val rhs = tokens[i + 1].toDouble()
            acc = when (op) {
                "+" -> acc + rhs
                "-" -> acc - rhs
                "*" -> acc * rhs
                "/" -> if (rhs == 0.0) return "Div/0" else acc / rhs
                else -> acc
            }
            i += 2
        }
        if (acc % 1.0 == 0.0) acc.toLong().toString() else "%.4f".format(acc).trimEnd('0').trimEnd('.')
    } catch (_: Throwable) {
        "Err"
    }
}

@Composable
private fun QuickFileDropMiniApp(onOpenExplorer: () -> Unit) {
    val context = LocalContext.current
    var filename by remember { mutableStateOf("drop_${System.currentTimeMillis() % 10000}.txt") }
    var content by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Drop snippet directly into ZacOS/Documents", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        OutlinedTextField(value = filename, onValueChange = { filename = it }, label = { Text("Filename") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Payload") }, modifier = Modifier.fillMaxWidth().weight(1f))
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.labelMedium, color = ZacEmerald)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val safeName = filename.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "drop.txt" }
                    val target = File(ZacOsDirectories.documentsDir(context), safeName)
                    status = runCatching {
                        target.writeText(content)
                        "Saved to ${target.name} (${target.length()} B)"
                    }.getOrElse { "Save error: ${it.message}" }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary)
            ) { Text("Save Drop") }
            OutlinedButton(onClick = onOpenExplorer) { Text("Open Explorer") }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SafeWebReaderMiniApp(
    initialUrl: String,
    onUrlChanged: (String) -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf(stripTrackingParams(initialUrl)) }
    var activeUrl by remember { mutableStateOf(urlInput) }
    var jsEnabled by remember { mutableStateOf(false) }
    var incognito by remember { mutableStateOf(true) }
    var pendingDownloadUrl by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                label = { Text("Safe URL (JS ${if (jsEnabled) "ON" else "OFF"})") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val sanitized = stripTrackingParams(normalizeHttpsUrl(urlInput))
                urlInput = sanitized
                activeUrl = sanitized
                onUrlChanged(sanitized)
                webViewRef?.loadUrl(sanitized)
            }) { Text("Go") }
            IconButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = "Open External Browser", tint = ZacCyan)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Domain: ${Uri.parse(activeUrl).host ?: "local"}", style = MaterialTheme.typography.labelSmall, color = ZacEmerald, modifier = Modifier.weight(1f))
            Text("JS", style = MaterialTheme.typography.labelSmall)
            Switch(checked = jsEnabled, onCheckedChange = {
                jsEnabled = it
                webViewRef?.settings?.javaScriptEnabled = it
                webViewRef?.reload()
            })
            Text("Incognito", style = MaterialTheme.typography.labelSmall)
            Switch(checked = incognito, onCheckedChange = { incognito = it })
            TextButton(onClick = {
                webViewRef?.clearCache(true)
                webViewRef?.clearHistory()
                CookieManager.getInstance().removeAllCookies(null)
            }) { Text("Clear") }
        }
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, ZacBorder, RoundedCornerShape(10.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    CookieManager.getInstance().setAcceptCookie(!incognito)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    settings.javaScriptEnabled = jsEnabled
                    settings.domStorageEnabled = !incognito
                    settings.allowFileAccess = false
                    settings.cacheMode = if (incognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        settings.safeBrowsingEnabled = true
                    }
                    setDownloadListener { url, _, _, _, _ -> pendingDownloadUrl = url }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val next = request?.url?.toString() ?: return false
                            val cleaned = stripTrackingParams(next)
                            urlInput = cleaned
                            activeUrl = cleaned
                            onUrlChanged(cleaned)
                            return false
                        }
                    }
                    loadUrl(activeUrl)
                    webViewRef = this
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    pendingDownloadUrl?.let { dlUrl ->
        AlertDialog(
            onDismissRequest = { pendingDownloadUrl = null },
            title = { Text("Confirm Download") },
            text = { Text("Safe Web Reader blocked an automatic download:\n$dlUrl") },
            confirmButton = {
                Button(onClick = {
                    pendingDownloadUrl = null
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }) { Text("Open in System Handler") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDownloadUrl = null }) { Text("Block") }
            }
        )
    }
}

fun normalizeHttpsUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true) -> trimmed
        trimmed.isBlank() -> "https://developer.android.com"
        else -> "https://$trimmed"
    }
}

fun stripTrackingParams(url: String): String {
    return try {
        val uri = Uri.parse(url)
        val blockedPrefixes = listOf("utm_", "fbclid", "gclid", "mc_cid", "mc_eid", "igshid")
        val names = uri.queryParameterNames.filter { name ->
            blockedPrefixes.none { name.startsWith(it, ignoreCase = true) }
        }
        val builder = uri.buildUpon().clearQuery()
        names.forEach { key ->
            uri.getQueryParameters(key).forEach { value -> builder.appendQueryParameter(key, value) }
        }
        builder.build().toString()
    } catch (_: Throwable) {
        url
    }
}

@Composable
private fun TextCodeEditorMiniApp(
    initialPath: String,
    onPathSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val docs = ZacOsDirectories.documentsDir(context)
    val defaultFile = remember(initialPath) {
        if (initialPath.isNotBlank() && File(initialPath).exists()) File(initialPath)
        else File(docs, "scratch_code.kt")
    }
    var filePath by remember { mutableStateOf(defaultFile.absolutePath) }
    var code by remember {
        mutableStateOf(
            if (defaultFile.exists()) runCatching { defaultFile.readText() }.getOrDefault("")
            else "// ZacOS Code Editor\nfun main() {\n    println(\"Hello ZacOS\")\n}\n"
        )
    }
    var status by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(File(filePath).name, style = MaterialTheme.typography.titleSmall, color = ZacCyan, modifier = Modifier.weight(1f))
            Button(onClick = {
                status = runCatching {
                    File(filePath).writeText(code)
                    onPathSaved(filePath)
                    "Saved ${File(filePath).length()} bytes"
                }.getOrElse { "Save error: ${it.message}" }
            }) { Text("Save") }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.labelSmall, color = ZacEmerald)
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}

@Composable
private fun UnitConverterMiniApp() {
    var category by remember { mutableStateOf("Storage") }
    var input by remember { mutableStateOf("1024") }
    val valNum = input.toDoubleOrNull() ?: 0.0
    val output = when (category) {
        "Storage" -> "${"%.2f".format(valNum)} MB = ${"%.3f".format(valNum / 1024.0)} GB (${(valNum * 1024).toLong()} KB)"
        "Temp" -> "${"%.1f".format(valNum)} °C = ${"%.1f".format(valNum * 9.0 / 5.0 + 32.0)} °F (${"%.2f".format(valNum + 273.15)} K)"
        else -> "${"%.2f".format(valNum)} km = ${"%.2f".format(valNum * 0.621371)} mi"
    }
    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Storage", "Temp", "Distance").forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Input Value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text(output, style = MaterialTheme.typography.titleSmall, color = ZacCyan)
    }
}

@Composable
private fun SystemInfoMiniApp() {
    val context = LocalContext.current
    val snap = remember { SystemTelemetry.collect(context) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Device: ${snap.deviceModel}", style = MaterialTheme.typography.titleSmall)
        Text("OS: ${snap.androidVersion}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        Text("CPU ABI: ${snap.cpuAbi} (${snap.cpuCores} cores)", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        Text("Hardware: ${snap.cpuHardware}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        Text("RAM: ${snap.usedRamMb} / ${snap.totalRamMb} MB used", style = MaterialTheme.typography.bodySmall, color = ZacCyan)
        Text("Storage Free: ${"%.2f".format(snap.freeStorageGb)} / ${"%.2f".format(snap.totalStorageGb)} GB", style = MaterialTheme.typography.bodySmall, color = ZacEmerald)
        Text("Battery: ${snap.batteryPercent}% (${snap.batteryTempC}°C)", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        Text("Network: ${snap.networkLabel} (Metered: ${snap.isMetered})", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
    }
}

@Composable
private fun TaskInspectorMiniApp(windows: List<WindowSessionEntity>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("Internal ZacOS Windows (${windows.size})", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
        }
        items(windows, key = { it.id }) { win ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ZacBgPrimary)
                    .border(1.dp, ZacBorder, RoundedCornerShape(8.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(win.title, style = MaterialTheme.typography.bodyMedium)
                    Text("App: ${win.appId} • Group: ${win.groupTag}", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                }
                ZacStatusBadge(
                    label = when {
                        win.isHibernated -> "HIBERNATED"
                        win.isMinimized -> "MINIMIZED"
                        else -> "ACTIVE"
                    },
                    color = if (win.isHibernated) ZacViolet else ZacEmerald
                )
            }
        }
    }
}

@Composable
private fun CommandConsoleMiniApp(onRunCommand: (String) -> String) {
    var cmd by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("ZacOS Command Console ready. Type a command (e.g. help, status, open terminal).") }
    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = output,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = ZacEmerald,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ZacBgPrimary)
                .padding(8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it },
                label = { Text("Command") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val res = onRunCommand(cmd)
                output = "$ $cmd\n$res"
                cmd = ""
            }) { Text("Run") }
        }
    }
}
