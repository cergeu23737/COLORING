package com.kot2010.coloring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat

class AdaptiveCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null
    private var lastSampleAt = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopCapture(); stopSelf(); return START_NOT_STICKY }
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                @Suppress("DEPRECATION")
                val data = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
                if (data == null) { stopSelf(); return START_NOT_STICKY }
                startForeground(NOTIFICATION_ID, createNotification())
                startCapture(resultCode, data)
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        stopCapture()
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(resultCode, data)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        val density = metrics.densityDpi

        worker = HandlerThread("ColoringAdaptive").also { it.start() }
        handler = Handler(worker!!.looper)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader!!.setOnImageAvailableListener({ source ->
            val image = runCatching { source.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            image.use {
                val now = SystemClock.elapsedRealtime()
                if (now - lastSampleAt >= SAMPLE_INTERVAL_MS) {
                    lastSampleAt = now
                    val color = averageTopColor(it)
                    runCatching { MiuiLightsClient.setCameraRing(color) }
                }
            }
        }, handler)

        display = projection!!.createVirtualDisplay(
            "COLORING Adaptive", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, handler
        )
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopCapture()
                stopSelf()
            }
        }, handler)
    }

    private fun averageTopColor(image: Image): Int {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val width = image.width
        val sampleHeight = (image.height * 0.12f).toInt().coerceAtLeast(1)
        val xStep = (width / 32).coerceAtLeast(1)
        val yStep = (sampleHeight / 8).coerceAtLeast(1)
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0L
        var y = 0
        while (y < sampleHeight) {
            var x = 0
            while (x < width) {
                val offset = y * rowStride + x * pixelStride
                if (offset + 2 < buffer.limit()) {
                    red += buffer.get(offset).toInt() and 0xFF
                    green += buffer.get(offset + 1).toInt() and 0xFF
                    blue += buffer.get(offset + 2).toInt() and 0xFF
                    count++
                }
                x += xStep
            }
            y += yStep
        }
        if (count == 0L) return 0xFF000000.toInt()
        return (0xFF shl 24) or
            (((red / count).toInt() and 0xFF) shl 16) or
            (((green / count).toInt() and 0xFF) shl 8) or
            ((blue / count).toInt() and 0xFF)
    }

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "COLORING Adaptive", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("COLORING — Adaptive")
            .setContentText("Подсветка повторяет средний цвет верхней части экрана")
            .setOngoing(true)
            .build()
    }

    private fun stopCapture() {
        display?.release()
        display = null
        reader?.setOnImageAvailableListener(null, null)
        reader?.close()
        reader = null
        val oldProjection = projection
        projection = null
        oldProjection?.stop()
        worker?.quitSafely()
        worker = null
        handler = null
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.kot2010.coloring.ADAPTIVE_START"
        const val ACTION_STOP = "com.kot2010.coloring.ADAPTIVE_STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "coloring_adaptive"
        private const val NOTIFICATION_ID = 1701
        private const val SAMPLE_INTERVAL_MS = 1000L
    }
}
