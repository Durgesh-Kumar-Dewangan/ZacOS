package com.example.authentication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacViolet
import kotlin.math.hypot

@Composable
fun PatternLockView(
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
    onPatternComplete: (List<Int>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var currentDragOffset by remember { mutableStateOf<Offset?>(null) }
    var canvasSize by remember { mutableStateOf(0f) }

    val lineColor = if (isError) ZacCrimson else ZacCyan

    fun nodeCenter(index: Int, size: Float): Offset {
        val row = index / 3
        val col = index % 3
        val step = size / 3f
        return Offset(col * step + step / 2f, row * step + step / 2f)
    }

    fun findHitNode(pos: Offset, size: Float): Int? {
        if (size <= 0f) return null
        val hitRadius = size / 7.2f
        for (i in 0 until 9) {
            val c = nodeCenter(i, size)
            if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) return i
        }
        return null
    }

    Canvas(
        modifier = modifier
            .widthIn(max = 300.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("pattern_lock_grid")
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        canvasSize = size.width.toFloat()
                        selectedNodes = emptyList()
                        currentDragOffset = start
                        findHitNode(start, canvasSize)?.let { node ->
                            selectedNodes = listOf(node)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentDragOffset = pos
                        val hit = findHitNode(pos, canvasSize)
                        if (hit != null && hit !in selectedNodes) {
                            selectedNodes = selectedNodes + hit
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        currentDragOffset = null
                        if (selectedNodes.isNotEmpty()) {
                            onPatternComplete(selectedNodes)
                        }
                        selectedNodes = emptyList()
                    },
                    onDragCancel = {
                        currentDragOffset = null
                        selectedNodes = emptyList()
                    }
                )
            }
    ) {
        canvasSize = size.width
        if (selectedNodes.isNotEmpty()) {
            val path = Path()
            selectedNodes.forEachIndexed { idx, node ->
                val center = nodeCenter(node, size.width)
                if (idx == 0) path.moveTo(center.x, center.y) else path.lineTo(center.x, center.y)
            }
            currentDragOffset?.let { drag -> path.lineTo(drag.x, drag.y) }
            drawPath(
                path = path,
                color = lineColor.copy(alpha = 0.85f),
                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        for (i in 0 until 9) {
            val center = nodeCenter(i, size.width)
            val selected = i in selectedNodes
            val outerColor = when {
                selected && isError -> ZacCrimson
                selected -> ZacCyan
                else -> ZacBorder
            }
            drawCircle(
                color = if (selected) outerColor.copy(alpha = 0.22f) else ZacSurface.copy(alpha = 0.7f),
                radius = if (selected) 34f else 24f,
                center = center
            )
            drawCircle(
                color = outerColor,
                radius = if (selected) 34f else 24f,
                center = center,
                style = Stroke(width = if (selected) 4f else 2f)
            )
            drawCircle(
                color = if (selected) (if (isError) ZacCrimson else ZacViolet) else Color.White.copy(alpha = 0.55f),
                radius = if (selected) 11f else 7f,
                center = center
            )
        }
    }
}
