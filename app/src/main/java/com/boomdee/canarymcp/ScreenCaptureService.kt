package com.boomdee.canarymcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var width = 0
    private var height = 0

    override fun onCreate() {
        super.onCreate()
        synchronized(lock) { instance = this }
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL_ID, "屏幕共享", NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification())
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, -1) ?: -1
        val data = intent?.getParcelableExtra<Intent>(EXTRA_DATA)
        if (projection == null && resultCode != -1 && data != null) {
            try {
                startProjection(resultCode, data)
            } catch (_: Exception) {
                releaseProjection(stopProjection = true)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        } else if (projection == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        val manager = getSystemService(MediaProjectionManager::class.java)
            ?: throw IllegalStateException("此设备不支持 Android 屏幕捕获。")
        val metrics = DisplayMetrics().also {
            (getSystemService(DISPLAY_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(it)
        }
        val scale = minOf(1f, 1600f / maxOf(metrics.widthPixels, metrics.heightPixels).toFloat())
        width = (metrics.widthPixels * scale).roundToInt().coerceAtLeast(1)
        height = (metrics.heightPixels * scale).roundToInt().coerceAtLeast(1)
        val captureReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val captureProjection = manager.getMediaProjection(resultCode, data)
            ?: throw IllegalStateException("Android 没有授予屏幕捕获权限。")
        reader = captureReader
        projection = captureProjection
        captureProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                releaseProjection(stopProjection = false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }, Handler(Looper.getMainLooper()))
        display = captureProjection.createVirtualDisplay(
            "CanaryMCP screen capture",
            width,
            height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            captureReader.surface,
            null,
            null,
        ) ?: throw IllegalStateException("Android 无法创建屏幕捕获显示。")
    }

    suspend fun capture(): CaptureResult = withContext(Dispatchers.IO) {
        val localReader = synchronized(lock) { reader }
            ?: throw IllegalStateException("屏幕捕获授权不存在或已过期，请在 App 中重新点击“开始屏幕共享/授权”。")
        var image: android.media.Image? = null
        repeat(20) {
            if (image == null) image = localReader.acquireLatestImage()
            if (image == null) delay(25)
        }
        val source = image ?: throw IllegalStateException("MediaProjection 未产生屏幕帧；请保持屏幕开启后重试。")
        source.use {
            val plane = it.planes[0]
            val bitmapWidth = plane.rowStride / plane.pixelStride
            val bitmap = Bitmap.createBitmap(bitmapWidth, height, Bitmap.Config.ARGB_8888)
            bitmap.copyPixelsFromBuffer(plane.buffer)
            val cropped = if (bitmapWidth == width) bitmap else Bitmap.createBitmap(bitmap, 0, 0, width, height)
            try {
                var current = cropped
                var quality = 76
                var bytes: ByteArray
                do {
                    val output = ByteArrayOutputStream()
                    current.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    bytes = output.toByteArray()
                    if (bytes.size > MAX_BYTES && quality > 65) {
                        quality -= 5
                    } else if (bytes.size > MAX_BYTES) {
                        val next = Bitmap.createScaledBitmap(
                            current,
                            (current.width * 0.85f).roundToInt().coerceAtLeast(1),
                            (current.height * 0.85f).roundToInt().coerceAtLeast(1),
                            true,
                        )
                        if (next !== current && current !== cropped) current.recycle()
                        current = next
                    }
                } while (bytes.size > MAX_BYTES && current.width > 1 && current.height > 1)
                val outputWidth = current.width
                val outputHeight = current.height
                if (current !== cropped) current.recycle()
                if (bytes.size > MAX_BYTES) throw IllegalStateException("截图压缩后仍超过 1 MiB，已拒绝上传。")
                CaptureResult(bytes, outputWidth, outputHeight)
            } finally {
                if (cropped !== bitmap) cropped.recycle()
                bitmap.recycle()
            }
        }
    }

    override fun onDestroy() {
        releaseProjection(stopProjection = true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun releaseProjection(stopProjection: Boolean) {
        val oldDisplay = display
        display = null
        oldDisplay?.release()
        val oldReader = reader
        reader = null
        oldReader?.close()
        val oldProjection = projection
        projection = null
        synchronized(lock) { if (instance === this) instance = null }
        if (stopProjection) oldProjection?.stop()
    }

    private fun notification(): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_menu_view)
        .setContentTitle("CanaryMCP 屏幕共享")
        .setContentText("屏幕内容可能包含敏感信息，仅在请求截图时上传")
        .setOngoing(true)
        .build()

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "result_data"
        const val MAX_BYTES = 1024 * 1024
        private const val CHANNEL_ID = "screen_capture"
        private const val NOTIFICATION_ID = 42
        private val lock = Any()
        private var instance: ScreenCaptureService? = null

        fun start(context: android.content.Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenCaptureService::class.java)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }

        suspend fun capture(): CaptureResult = synchronized(lock) { instance }?.capture()
            ?: throw IllegalStateException("屏幕共享未启动；请先在 App 中完成系统授权。")

        fun isRunning(): Boolean = synchronized(lock) { instance?.reader != null && instance?.projection != null }
    }

    data class CaptureResult(val bytes: ByteArray, val width: Int, val height: Int)
}
