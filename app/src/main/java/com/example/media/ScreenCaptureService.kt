package com.example.media

import android.app.Activity
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.core.PilotConfig
import com.example.overlay.OverlayStateBus
import kotlin.math.abs

/**
 * Low-fps (1–2 fps) MediaProjection foreground service with block-sampling frame diff.
 * Frames that have not meaningfully changed are discarded so bandwidth and battery stay low.
 */
class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var lastFrameMs: Long = 0L
    private var lastSampleGrid: IntArray? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val dataIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || dataIntent == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        startProjection(resultCode, dataIntent)
        return START_NOT_STICKY
    }

    private fun startForegroundSafely() {
        val notification: Notification = NotificationCompat.Builder(this, PilotConfig.CHANNEL_CAPTURE)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("${PilotConfig.APP_NAME} canlı ekran bağlamı")
            .setContentText("Düşük FPS fark-tabanlı akış aktif (overlay hariç).")
            .setOngoing(true)
            .setSilent(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PilotConfig.NOTIF_ID_CAPTURE,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(PilotConfig.NOTIF_ID_CAPTURE, notification)
        }
    }

    private fun startProjection(resultCode: Int, dataIntent: Intent) {
        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mgr.getMediaProjection(resultCode, dataIntent) ?: return
            mediaProjection = projection

            val dm = resources.displayMetrics
            val scale = (PilotConfig.MAX_CAPTURE_DIMENSION_PX.toFloat() / maxOf(dm.widthPixels, dm.heightPixels))
                .coerceAtMost(1f)
            val width = (dm.widthPixels * scale).toInt().coerceAtLeast(360)
            val height = (dm.heightPixels * scale).toInt().coerceAtLeast(640)

            imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2).apply {
                setOnImageAvailableListener({ reader ->
                    val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                    try {
                        val now = System.currentTimeMillis()
                        val minIntervalMs = (1000f / PilotConfig.DEFAULT_CAPTURE_FPS).toLong()
                        if (now - lastFrameMs < minIntervalMs) return@setOnImageAvailableListener

                        val plane = image.planes[0]
                        val rowPadding = plane.rowStride - plane.pixelStride * width
                        val bitmap = Bitmap.createBitmap(
                            width + rowPadding / plane.pixelStride,
                            height,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.copyPixelsFromBuffer(plane.buffer)
                        val cropped = Bitmap.createBitmap(bitmap, 0, 0, width, height)
                        if (cropped != bitmap) bitmap.recycle()

                        if (hasSignificantFrameDiff(cropped)) {
                            lastFrameMs = now
                            OverlayStateBus.updateDiffFrame(cropped)
                        } else {
                            cropped.recycle()
                        }
                    } finally {
                        image.close()
                    }
                }, null)
            }

            virtualDisplay = projection.createVirtualDisplay(
                "PilotLowFpsCapture",
                width,
                height,
                dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                null
            )

            OverlayStateBus.updateState { it.copy(isScreenCaptureActive = true) }
            Log.d(TAG, "Low-fps MediaProjection started (${width}x${height})")
        } catch (e: Exception) {
            Log.e(TAG, "MediaProjection failed", e)
            stopSelf()
        }
    }

    /**
     * Lightweight 12x12 luminance grid comparison to suppress unchanged frames.
     */
    private fun hasSignificantFrameDiff(bitmap: Bitmap): Boolean {
        val cols = 12
        val rows = 12
        val current = IntArray(cols * rows)
        var idx = 0
        for (r in 0 until rows) {
            val y = ((r + 0.5f) / rows * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
            for (c in 0 until cols) {
                val x = ((c + 0.5f) / cols * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                val px = bitmap.getPixel(x, y)
                current[idx++] = (Color.red(px) * 30 + Color.green(px) * 59 + Color.blue(px) * 11) / 100
            }
        }
        val prev = lastSampleGrid
        lastSampleGrid = current
        if (prev == null) return true

        var changed = 0
        for (i in current.indices) {
            if (abs(current[i] - prev[i]) > 14) changed++
        }
        val diffPercent = changed * 100f / current.size
        return diffPercent >= PilotConfig.FRAME_DIFF_THRESHOLD_PERCENT
    }

    private fun stopCapture() {
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.stop()
        mediaProjection = null
        OverlayStateBus.updateState { it.copy(isScreenCaptureActive = false) }
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PilotCapture"
        const val ACTION_STOP = "com.example.media.STOP_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
    }
}
