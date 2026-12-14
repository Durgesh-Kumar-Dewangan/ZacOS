package com.example.capture

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.common.ZacScreenHeader
import com.example.database.CaptureRecordEntity
import com.example.database.ZacOsDirectories
import com.example.filemanager.FileManagerEngine
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacViolet
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

enum class EditorTool { FREEHAND, HIGHLIGHT, ARROW, RECT, CIRCLE, BLUR, PIXELATE, TEXT }

data class EditorAnnotation(
    val tool: EditorTool,
    val color: Color,
    val points: List<Offset>,
    val text: String = ""
)

@Composable
fun ScreenshotEditorScreen(
    imagePath: String,
    workspaceId: String,
    onSavedCapture: (CaptureRecordEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val baseBitmap = remember(imagePath) {
        val f = File(imagePath)
        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
    var workingBitmap by remember(baseBitmap) { mutableStateOf(baseBitmap) }
    var activeTool by remember { mutableStateOf(EditorTool.FREEHAND) }
    var activeColor by remember { mutableStateOf(ZacCyan) }
    val annotations = remember { mutableStateListOf<EditorAnnotation>() }
    val redoStack = remember { mutableStateListOf<EditorAnnotation>() }
    var draftPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var showTextDialog by remember { mutableStateOf<Offset?>(null) }
    var textDraft by remember { mutableStateOf("") }
    var canvasWidth by remember { mutableIntStateOf(1) }
    var canvasHeight by remember { mutableIntStateOf(1) }
    var statusMsg by remember { mutableStateOf("") }

    fun exportBitmap(): Bitmap? {
        val src = workingBitmap ?: return null
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = AndroidCanvas(out)
        val sx = out.width.toFloat() / canvasWidth.coerceAtLeast(1)
        val sy = out.height.toFloat() / canvasHeight.coerceAtLeast(1)

        annotations.forEach { ann ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ann.color.toArgb()
                strokeWidth = if (ann.tool == EditorTool.HIGHLIGHT) 28f * sx else 8f * sx
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                if (ann.tool == EditorTool.HIGHLIGHT) alpha = 95
            }
            val pts = ann.points.map { Offset(it.x * sx, it.y * sy) }
            if (pts.isEmpty()) return@forEach
            val first = pts.first()
            val last = pts.last()
            when (ann.tool) {
                EditorTool.FREEHAND, EditorTool.HIGHLIGHT -> {
                    val p = AndroidPath().apply {
                        moveTo(first.x, first.y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    c.drawPath(p, paint)
                }
                EditorTool.RECT -> {
                    c.drawRect(minOf(first.x, last.x), minOf(first.y, last.y), maxOf(first.x, last.x), maxOf(first.y, last.y), paint)
                }
                EditorTool.CIRCLE -> {
                    val r = minOf(kotlin.math.abs(last.x - first.x), kotlin.math.abs(last.y - first.y)) / 2f
                    c.drawCircle((first.x + last.x) / 2f, (first.y + last.y) / 2f, r.coerceAtLeast(10f), paint)
                }
                EditorTool.ARROW -> {
                    c.drawLine(first.x, first.y, last.x, last.y, paint)
                }
                EditorTool.BLUR, EditorTool.PIXELATE -> {
                    val l = minOf(first.x, last.x).toInt().coerceIn(0, out.width - 1)
                    val t = minOf(first.y, last.y).toInt().coerceIn(0, out.height - 1)
                    val r = maxOf(first.x, last.x).toInt().coerceIn(l + 1, out.width)
                    val b = maxOf(first.y, last.y).toInt().coerceIn(t + 1, out.height)
                    val region = Bitmap.createBitmap(out, l, t, r - l, b - t)
                    val block = if (ann.tool == EditorTool.PIXELATE) 16 else 8
                    val down = Bitmap.createScaledBitmap(region, ((r - l) / block).coerceAtLeast(1), ((b - t) / block).coerceAtLeast(1), false)
                    val up = Bitmap.createScaledBitmap(down, r - l, b - t, ann.tool == EditorTool.BLUR)
                    c.drawBitmap(up, l.toFloat(), t.toFloat(), null)
                }
                EditorTool.TEXT -> {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ann.color.toArgb()
                        textSize = 42f * sx
                        style = Paint.Style.FILL
                    }
                    c.drawText(ann.text, first.x, first.y, tp)
                }
            }
        }
        return out
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Screenshot Editor", subtitle = File(imagePath).name, onBack = onBack) {
            IconButton(onClick = {
                if (annotations.isNotEmpty()) {
                    redoStack.add(annotations.removeAt(annotations.lastIndex))
                }
            }) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = ZacCyan) }
            IconButton(onClick = {
                if (redoStack.isNotEmpty()) {
                    annotations.add(redoStack.removeAt(redoStack.lastIndex))
                }
            }) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = ZacCyan) }
            IconButton(onClick = {
                workingBitmap?.let { bmp ->
                    val m = Matrix().apply { postRotate(90f) }
                    workingBitmap = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                }
            }) { Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate 90", tint = ZacCyan) }
            IconButton(onClick = {
                workingBitmap?.let { bmp ->
                    val cw = (bmp.width * 0.85f).toInt().coerceAtLeast(1)
                    val ch = (bmp.height * 0.85f).toInt().coerceAtLeast(1)
                    val cx = (bmp.width - cw) / 2
                    val cy = (bmp.height - ch) / 2
                    workingBitmap = Bitmap.createBitmap(bmp, cx, cy, cw, ch)
                    statusMsg = "Center cropped 85%"
                }
            }) { Icon(Icons.Default.Crop, contentDescription = "Crop", tint = ZacAmber) }
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(EditorTool.entries) { tool ->
                FilterChip(selected = activeTool == tool, onClick = { activeTool = tool }, label = { Text(tool.name) })
            }
        }

        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ZacCyan, ZacCrimson, ZacEmerald, ZacAmber, ZacViolet, Color.White).forEach { col ->
                OutlinedButton(
                    onClick = { activeColor = col },
                    modifier = Modifier.size(30.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.size(16.dp).background(col, RoundedCornerShape(4.dp)))
                }
            }
            if (statusMsg.isNotBlank()) Text(statusMsg, color = ZacEmerald, style = MaterialTheme.typography.labelSmall)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ZacBgSecondary)
                .border(1.dp, ZacBorder, RoundedCornerShape(16.dp))
        ) {
            val bmp = workingBitmap
            if (bmp == null) {
                Text("Unable to load screenshot image.", modifier = Modifier.align(Alignment.Center))
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeTool, activeColor) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    canvasWidth = size.width
                                    canvasHeight = size.height
                                    if (activeTool == EditorTool.TEXT) {
                                        showTextDialog = start
                                    } else {
                                        draftPoints = listOf(start)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (activeTool != EditorTool.TEXT) {
                                        draftPoints = draftPoints + change.position
                                    }
                                },
                                onDragEnd = {
                                    if (draftPoints.isNotEmpty() && activeTool != EditorTool.TEXT) {
                                        annotations.add(EditorAnnotation(activeTool, activeColor, draftPoints))
                                        redoStack.clear()
                                    }
                                    draftPoints = emptyList()
                                }
                            )
                        }
                ) {
                    canvasWidth = size.width.toInt()
                    canvasHeight = size.height.toInt()
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt())
                    )
                    val allToDraw = if (draftPoints.isNotEmpty()) annotations + EditorAnnotation(activeTool, activeColor, draftPoints) else annotations
                    allToDraw.forEach { ann ->
                        val pts = ann.points
                        if (pts.isEmpty()) return@forEach
                        val first = pts.first()
                        val last = pts.last()
                        when (ann.tool) {
                            EditorTool.FREEHAND, EditorTool.HIGHLIGHT -> {
                                val p = Path().apply {
                                    moveTo(first.x, first.y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path = p,
                                    color = if (ann.tool == EditorTool.HIGHLIGHT) ann.color.copy(alpha = 0.35f) else ann.color,
                                    style = Stroke(width = if (ann.tool == EditorTool.HIGHLIGHT) 26f else 6f, cap = StrokeCap.Round)
                                )
                            }
                            EditorTool.RECT, EditorTool.BLUR, EditorTool.PIXELATE -> {
                                drawRect(
                                    color = if (ann.tool == EditorTool.RECT) ann.color else Color.Black.copy(alpha = 0.45f),
                                    topLeft = Offset(min(first.x, last.x), min(first.y, last.y)),
                                    size = Size(kotlin.math.abs(last.x - first.x), kotlin.math.abs(last.y - first.y)),
                                    style = if (ann.tool == EditorTool.RECT) Stroke(5f) else androidx.compose.ui.graphics.drawscope.Fill
                                )
                            }
                            EditorTool.CIRCLE -> {
                                val r = min(kotlin.math.abs(last.x - first.x), kotlin.math.abs(last.y - first.y)) / 2f
                                drawCircle(ann.color, radius = r.coerceAtLeast(8f), center = Offset((first.x + last.x) / 2f, (first.y + last.y) / 2f), style = Stroke(5f))
                            }
                            EditorTool.ARROW -> {
                                drawLine(ann.color, first, last, strokeWidth = 6f, cap = StrokeCap.Round)
                            }
                            EditorTool.TEXT -> {
                                drawCircle(ann.color, radius = 8f, center = first)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val exported = exportBitmap() ?: return@Button
                    val out = File(ZacOsDirectories.editedCapturesDir(context), "ZacOS_Edited_${System.currentTimeMillis()}.png")
                    FileOutputStream(out).use { exported.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    onSavedCapture(
                        CaptureRecordEntity(
                            id = UUID.randomUUID().toString(),
                            title = out.name,
                            filePath = out.absolutePath,
                            category = "Edited",
                            mimeType = "image/png",
                            width = exported.width,
                            height = exported.height,
                            sizeBytes = out.length(),
                            workspaceId = workspaceId
                        )
                    )
                    statusMsg = "Saved ${out.name}"
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Edited")
            }
            OutlinedButton(
                onClick = {
                    val f = File(imagePath)
                    if (f.exists()) FileManagerEngine.shareFile(context, f)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }
    }

    showTextDialog?.let { anchor ->
        AlertDialog(
            onDismissRequest = { showTextDialog = null },
            title = { Text("Add Text Annotation") },
            text = { OutlinedTextField(value = textDraft, onValueChange = { textDraft = it }, label = { Text("Annotation Text") }) },
            confirmButton = {
                Button(onClick = {
                    if (textDraft.isNotBlank()) {
                        annotations.add(EditorAnnotation(EditorTool.TEXT, activeColor, listOf(anchor), textDraft))
                    }
                    textDraft = ""
                    showTextDialog = null
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = null }) { Text("Cancel") }
            }
        )
    }
}
