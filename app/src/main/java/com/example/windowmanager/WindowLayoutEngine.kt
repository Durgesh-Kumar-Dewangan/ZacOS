package com.example.windowmanager

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import com.example.database.WindowSessionEntity
import java.util.UUID

object WindowLayoutEngine {
    fun snapLeft(w: WindowSessionEntity): WindowSessionEntity =
        w.copy(xNorm = 0.01f, yNorm = 0.02f, widthNorm = 0.485f, heightNorm = 0.94f, isMinimized = false, isMaximized = false, isHibernated = false)

    fun snapRight(w: WindowSessionEntity): WindowSessionEntity =
        w.copy(xNorm = 0.505f, yNorm = 0.02f, widthNorm = 0.485f, heightNorm = 0.94f, isMinimized = false, isMaximized = false, isHibernated = false)

    fun snapTop(w: WindowSessionEntity): WindowSessionEntity =
        w.copy(xNorm = 0.01f, yNorm = 0.02f, widthNorm = 0.98f, heightNorm = 0.47f, isMinimized = false, isMaximized = false, isHibernated = false)

    fun snapBottom(w: WindowSessionEntity): WindowSessionEntity =
        w.copy(xNorm = 0.01f, yNorm = 0.51f, widthNorm = 0.98f, heightNorm = 0.47f, isMinimized = false, isMaximized = false, isHibernated = false)

    fun cascade(windows: List<WindowSessionEntity>): List<WindowSessionEntity> {
        return windows.mapIndexed { idx, w ->
            val offset = (idx % 5) * 0.05f
            w.copy(
                xNorm = (0.04f + offset).coerceAtMost(0.25f),
                yNorm = (0.04f + offset).coerceAtMost(0.30f),
                widthNorm = 0.72f,
                heightNorm = 0.54f,
                isMinimized = false,
                isMaximized = false,
                isHibernated = false,
                zOrder = idx + 1
            )
        }
    }

    fun tileGrid(windows: List<WindowSessionEntity>): List<WindowSessionEntity> {
        if (windows.isEmpty()) return emptyList()
        val cols = if (windows.size == 1) 1 else 2
        val rows = ((windows.size + cols - 1) / cols).coerceAtLeast(1)
        val cellW = (0.98f - 0.02f * (cols - 1)) / cols
        val cellH = (0.96f - 0.02f * (rows - 1)) / rows
        return windows.mapIndexed { idx, w ->
            val r = idx / cols
            val c = idx % cols
            w.copy(
                xNorm = 0.01f + c * (cellW + 0.02f),
                yNorm = 0.02f + r * (cellH + 0.02f),
                widthNorm = cellW,
                heightNorm = cellH,
                isMinimized = false,
                isMaximized = false,
                isHibernated = false
            )
        }
    }

    fun applyHibernationLimit(
        windows: List<WindowSessionEntity>,
        maxActive: Int
    ): List<WindowSessionEntity> {
        val activeOrdered = windows.filter { !it.isMinimized && !it.isHibernated }
            .sortedByDescending { it.zOrder }
        if (activeOrdered.size <= maxActive) return windows
        val keepIds = activeOrdered.take(maxActive).map { it.id }.toSet()
        return windows.map { w ->
            if (!w.isMinimized && !w.isHibernated && w.id !in keepIds) {
                w.copy(isHibernated = true)
            } else {
                w
            }
        }
    }

    fun serializeWindows(windows: List<WindowSessionEntity>): String =
        windows.joinToString(";") { w ->
            "${w.appId}|${w.title.replace("|", " ").replace(";", " ")}|${w.xNorm}|${w.yNorm}|${w.widthNorm}|${w.heightNorm}"
        }

    fun deserializeToSessions(serialized: String, workspaceId: String): List<WindowSessionEntity> {
        return serialized.split(";")
            .filter { it.isNotBlank() }
            .mapIndexedNotNull { idx, entry ->
                val parts = entry.split("|")
                if (parts.size < 6) return@mapIndexedNotNull null
                WindowSessionEntity(
                    id = UUID.randomUUID().toString(),
                    workspaceId = workspaceId,
                    appId = parts[0],
                    title = parts[1],
                    xNorm = parts[2].toFloatOrNull() ?: 0.05f,
                    yNorm = parts[3].toFloatOrNull() ?: 0.05f,
                    widthNorm = parts[4].toFloatOrNull() ?: 0.85f,
                    heightNorm = parts[5].toFloatOrNull() ?: 0.50f,
                    zOrder = idx + 1
                )
            }
    }

    fun launchExternalAppAdjacent(context: Context, packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val options = ActivityOptions.makeBasic()
                options.setLaunchBounds(Rect(100, 140, 960, 1300))
                context.startActivity(launchIntent, options.toBundle())
            } else {
                context.startActivity(launchIntent)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }
}
