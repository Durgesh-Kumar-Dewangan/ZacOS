package com.example.capture

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.provider.MediaStore
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.drawToBitmap
import com.example.database.CaptureRecordEntity
import com.example.database.ZacOsDatabase
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class CaptureUiState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val lastScreenshotPath: String? = null,
    val errorMessage: String? = null
)

class CaptureController(
    private val context: Context,
    private val db: ZacOsDatabase,
    private val preferences: ZacOsPreferences
) {
    private val _state = MutableStateFlow(CaptureUiState())
    val state = _state.asStateFlow()

    fun createMediaProjectionIntent(): Intent {
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        return mgr.createScreenCaptureIntent()
    }

    fun updateRecordingState(isRecording: Boolean, isPaused: Boolean, elapsedMs: Long) {
        _state.value = _state.value.copy(
            isRecording = isRecording,
            isPaused = isPaused,
            elapsedMs = elapsedMs,
            errorMessage = null
        )
    }

    fun updateRecordingPaused(isPaused: Boolean) {
        _state.value = _state.value.copy(isPaused = isPaused)
    }

    fun setError(msg: String) {
        _state.value = _state.value.copy(errorMessage = msg)
    }

    fun clearPreviewBanner() {
        _state.value = _state.value.copy(lastScreenshotPath = null)
    }

    suspend fun saveCaptureRecord(record: CaptureRecordEntity) {
        db.captureDao().upsert(record)
        if (record.category == "Screenshots") {
            _state.value = _state.value.copy(lastScreenshotPath = record.filePath)
        }
    }

    /**
     * Captures the active ZacOS Compose root view cleanly without requiring MediaProjection
     * for internal buttonless ZacOS screenshots, saving to ZacOS/Captures/Screenshots and MediaStore.
     */
    suspend fun captureInternalViewScreenshot(
        view: View,
        workspaceId: String
    ): CaptureRecordEntity? = withContext(Dispatchers.Main) {
        try {
            val bitmap = view.drawToBitmap(Bitmap.Config.ARGB_8888)
            val file = withContext(Dispatchers.IO) {
                val outFile = File(
                    ZacOsDirectories.screenshotsDir(context),
                    "ZacOS_Shot_${System.currentTimeMillis()}.png"
                )
                FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                exportImageToMediaStore(outFile, bitmap)
                outFile
            }
            val record = CaptureRecordEntity(
                id = UUID.randomUUID().toString(),
                title = file.name,
                filePath = file.absolutePath,
                category = "Screenshots",
                mimeType = "image/png",
                width = bitmap.width,
                height = bitmap.height,
                sizeBytes = file.length(),
                workspaceId = workspaceId
            )
            bitmap.recycle()
            saveCaptureRecord(record)
            record
        } catch (t: Throwable) {
            setError("Screenshot failed: ${t.message}")
            null
        }
    }

    private fun exportImageToMediaStore(file: File, bitmap: Bitmap) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZacOS/Screenshots")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
        }
    }

    fun startMediaProjectionRecording(
        resultCode: Int,
        data: Intent,
        resolution: String,
        fps: Int,
        recordMic: Boolean,
        workspaceId: String
    ) {
        val intent = Intent(context, CaptureForegroundService::class.java).apply {
            action = CaptureForegroundService.ACTION_START_RECORDING
            putExtra(CaptureForegroundService.EXTRA_RESULT_CODE, resultCode)
            putExtra(CaptureForegroundService.EXTRA_RESULT_DATA, data)
            putExtra(CaptureForegroundService.EXTRA_RESOLUTION, resolution)
            putExtra(CaptureForegroundService.EXTRA_FPS, fps)
            putExtra(CaptureForegroundService.EXTRA_RECORD_MIC, recordMic)
            putExtra(CaptureForegroundService.EXTRA_WORKSPACE_ID, workspaceId)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun startMediaProjectionScreenshot(
        resultCode: Int,
        data: Intent,
        workspaceId: String
    ) {
        val intent = Intent(context, CaptureForegroundService::class.java).apply {
            action = CaptureForegroundService.ACTION_TAKE_SCREENSHOT
            putExtra(CaptureForegroundService.EXTRA_RESULT_CODE, resultCode)
            putExtra(CaptureForegroundService.EXTRA_RESULT_DATA, data)
            putExtra(CaptureForegroundService.EXTRA_WORKSPACE_ID, workspaceId)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pauseRecording() {
        if (!_state.value.isRecording) return
        runCatching {
            context.startService(Intent(context, CaptureForegroundService::class.java).setAction(CaptureForegroundService.ACTION_PAUSE_RECORDING))
        }
    }

    fun resumeRecording() {
        if (!_state.value.isRecording) return
        runCatching {
            context.startService(Intent(context, CaptureForegroundService::class.java).setAction(CaptureForegroundService.ACTION_RESUME_RECORDING))
        }
    }

    fun stopRecording() {
        runCatching {
            context.startService(Intent(context, CaptureForegroundService::class.java).setAction(CaptureForegroundService.ACTION_STOP_CAPTURE))
        }.onFailure {
            updateRecordingState(isRecording = false, isPaused = false, elapsedMs = 0L)
        }
    }
}
