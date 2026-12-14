package com.example.capture

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ZacOsApplication
import com.example.database.CaptureRecordEntity
import com.example.database.ZacOsDirectories
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class CaptureForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var imageReader: ImageReader? = null
    private var timerJob: Job? = null
    private var activeVideoFile: File? = null
    private var activeWorkspaceId: String = "personal"
    private var recordingWidth: Int = 720
    private var recordingHeight: Int = 1280
    private var recordingStartMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        val app = ZacOsApplication.from(this)

        when (action) {
            ACTION_START_RECORDING -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val dataIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                val requestedMic = intent.getBooleanExtra(EXTRA_RECORD_MIC, false)
                val hasMicPerm = requestedMic && ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                val resolution = intent.getStringExtra(EXTRA_RESOLUTION) ?: "720p"
                val fps = intent.getIntExtra(EXTRA_FPS, 30)
                activeWorkspaceId = intent.getStringExtra(EXTRA_WORKSPACE_ID) ?: "personal"

                if (resultCode != Activity.RESULT_OK || dataIntent == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundWithType(hasMicPerm)
                beginRecording(app, resultCode, dataIntent, resolution, fps, hasMicPerm)
            }

            ACTION_TAKE_SCREENSHOT -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val dataIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                activeWorkspaceId = intent.getStringExtra(EXTRA_WORKSPACE_ID) ?: "personal"
                if (resultCode != Activity.RESULT_OK || dataIntent == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundWithType(false)
                takeProjectionScreenshot(app, resultCode, dataIntent)
            }

            ACTION_PAUSE_RECORDING -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    runCatching { mediaRecorder?.pause() }
                    app.captureController.updateRecordingPaused(true)
                }
            }

            ACTION_RESUME_RECORDING -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    runCatching { mediaRecorder?.resume() }
                    app.captureController.updateRecordingPaused(false)
                }
            }

            ACTION_STOP_CAPTURE -> {
                stopAndFinalizeCapture(app)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithType(withMic: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.capture_channel_name), NotificationManager.IMPORTANCE_LOW)
            )
        }
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, CaptureForegroundService::class.java).setAction(ACTION_STOP_CAPTURE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_capture_tile)
            .setContentTitle("ZacOS Capture Studio")
            .setContentText("Screen capture active — tap Stop to end")
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val types = if (withMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            startForeground(NOTIF_ID, notif, types)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun beginRecording(
        app: ZacOsApplication,
        resultCode: Int,
        data: Intent,
        resolution: String,
        fps: Int,
        recordMic: Boolean
    ) {
        val mgr = getSystemService(MediaProjectionManager::class.java)
        val projection = mgr.getMediaProjection(resultCode, data) ?: run {
            stopSelf()
            return
        }
        mediaProjection = projection
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopAndFinalizeCapture(app)
            }
        }, Handler(Looper.getMainLooper()))

        val dm = resources.displayMetrics
        val targetW = if (resolution == "1080p") 1080 else 720
        val targetH = if (resolution == "1080p") 1920 else 1280
        // Keep even dimensions for MediaCodec / MediaRecorder compatibility
        recordingWidth = (if (dm.widthPixels > dm.heightPixels) targetH else targetW) and 0xFFFE
        recordingHeight = (if (dm.widthPixels > dm.heightPixels) targetW else targetH) and 0xFFFE

        val outFile = File(
            ZacOsDirectories.recordingsDir(this),
            "ZacOS_Rec_${System.currentTimeMillis()}.mp4"
        )
        activeVideoFile = outFile

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            if (recordMic) recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.setVideoSize(recordingWidth, recordingHeight)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (recordMic) recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setVideoEncodingBitRate(if (resolution == "1080p") 8_000_000 else 4_500_000)
            recorder.setVideoFrameRate(fps.coerceIn(24, 60))
            recorder.prepare()

            virtualDisplay = projection.createVirtualDisplay(
                "ZacOS_ScreenRecord",
                recordingWidth,
                recordingHeight,
                dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                null
            )
            recorder.start()
            mediaRecorder = recorder
            recordingStartMs = System.currentTimeMillis()
            app.captureController.updateRecordingState(isRecording = true, isPaused = false, elapsedMs = 0L)

            timerJob?.cancel()
            timerJob = serviceScope.launch {
                while (isActive) {
                    delay(1000L)
                    if (!app.captureController.state.value.isPaused) {
                        val next = app.captureController.state.value.elapsedMs + 1000L
                        app.captureController.updateRecordingState(isRecording = true, isPaused = false, elapsedMs = next)
                    }
                }
            }
        } catch (t: Throwable) {
            app.captureController.setError("Recording failed: ${t.message}")
            cleanupResources()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun takeProjectionScreenshot(app: ZacOsApplication, resultCode: Int, data: Intent) {
        val mgr = getSystemService(MediaProjectionManager::class.java)
        val projection = mgr.getMediaProjection(resultCode, data) ?: run {
            stopSelf()
            return
        }
        mediaProjection = projection
        val dm = resources.displayMetrics
        val w = dm.widthPixels.coerceAtLeast(720)
        val h = dm.heightPixels.coerceAtLeast(1280)
        val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        val handler = Handler(Looper.getMainLooper())
        val captured = AtomicBoolean(false)

        fun finalizeCapture() {
            cleanupResources()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelf()
        }

        fun consumeFrame() {
            if (!captured.compareAndSet(false, true)) return
            val img = runCatching { reader.acquireLatestImage() }.getOrNull()
            if (img != null) {
                try {
                    val plane = img.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = (rowStride - pixelStride * w).coerceAtLeast(0)
                    val rawBmp = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888)
                    rawBmp.copyPixelsFromBuffer(buffer)
                    val cropped = Bitmap.createBitmap(rawBmp, 0, 0, w, h)
                    rawBmp.recycle()

                    val outFile = File(ZacOsDirectories.screenshotsDir(this), "ZacOS_Shot_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { cropped.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    cropped.recycle()

                    serviceScope.launch(Dispatchers.IO) {
                        app.captureController.saveCaptureRecord(
                            CaptureRecordEntity(
                                id = UUID.randomUUID().toString(),
                                title = outFile.name,
                                filePath = outFile.absolutePath,
                                category = "Screenshots",
                                mimeType = "image/png",
                                width = w,
                                height = h,
                                sizeBytes = outFile.length(),
                                workspaceId = activeWorkspaceId
                            )
                        )
                    }
                } finally {
                    img.close()
                }
            }
            finalizeCapture()
        }

        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (captured.compareAndSet(false, true)) {
                    finalizeCapture()
                }
            }
        }, handler)

        reader.setOnImageAvailableListener({
            consumeFrame()
        }, handler)

        virtualDisplay = projection.createVirtualDisplay(
            "ZacOS_Screenshot",
            w, h, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null, handler
        )

        handler.postDelayed({
            if (!captured.get()) {
                consumeFrame()
            }
        }, 1500L)
    }

    private fun stopAndFinalizeCapture(app: ZacOsApplication) {
        timerJob?.cancel()
        timerJob = null
        val savedFile = activeVideoFile
        val elapsed = app.captureController.state.value.elapsedMs
        runCatching { mediaRecorder?.stop() }
        cleanupResources()
        app.captureController.updateRecordingState(isRecording = false, isPaused = false, elapsedMs = 0L)

        if (savedFile != null && savedFile.exists() && savedFile.length() > 0L) {
            serviceScope.launch(Dispatchers.IO) {
                app.captureController.saveCaptureRecord(
                    CaptureRecordEntity(
                        id = UUID.randomUUID().toString(),
                        title = savedFile.name,
                        filePath = savedFile.absolutePath,
                        category = "Recordings",
                        mimeType = "video/mp4",
                        width = recordingWidth,
                        height = recordingHeight,
                        durationMs = elapsed,
                        sizeBytes = savedFile.length(),
                        workspaceId = activeWorkspaceId
                    )
                )
            }
        }
        activeVideoFile = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanupResources() {
        runCatching { mediaRecorder?.reset(); mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    override fun onDestroy() {
        cleanupResources()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "zacos_capture_studio"
        const val NOTIF_ID = 4401
        const val ACTION_START_RECORDING = "com.example.capture.START_RECORDING"
        const val ACTION_TAKE_SCREENSHOT = "com.example.capture.TAKE_SCREENSHOT"
        const val ACTION_PAUSE_RECORDING = "com.example.capture.PAUSE"
        const val ACTION_RESUME_RECORDING = "com.example.capture.RESUME"
        const val ACTION_STOP_CAPTURE = "com.example.capture.STOP"

        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_RECORD_MIC = "record_mic"
        const val EXTRA_RESOLUTION = "resolution"
        const val EXTRA_FPS = "fps"
        const val EXTRA_WORKSPACE_ID = "workspace_id"
    }
}
