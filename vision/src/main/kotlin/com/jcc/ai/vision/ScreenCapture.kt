package com.jcc.ai.vision

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import java.nio.ByteBuffer

/** MediaProjection 帧源：授权后在 ImageReader 回调里拿 RGBA 帧。 */
class MediaProjectionCapture(private val ctx: Context) : FrameSource {
    private var reader: ImageReader? = null
    private var projection: MediaProjection? = null
    private var latest: Frame? = null

    fun requestPermission(activity: Activity, reqCode: Int) {
        val m = ctx.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        activity.startActivityForResult(m.createScreenCaptureIntent(), reqCode)
    }

    fun onResult(data: Intent?, w: Int, h: Int, dpi: Int) {
        val d = data ?: return
        val m = ctx.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val p = m.getMediaProjection(-1, d) ?: return
        projection = p
        reader = ImageReader.newInstance(w, h, android.graphics.PixelFormat.RGBA_8888, 3)
        p.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { reader?.close() }
        }, Handler(Looper.getMainLooper()))
        p.createVirtualDisplay("jcc-ai", w, h, dpi,
            android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, null)
        val r = reader!!
        r.setOnImageAvailableListener({ ir ->
            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = img.planes[0]
                val buf: ByteBuffer = plane.buffer
                val bytes = ByteArray(buf.remaining()); buf.get(bytes)
                latest = Frame(img.width, img.height, bytes, System.currentTimeMillis())
            } finally { img.close() }
        }, Handler(Looper.getMainLooper()))
    }

    override fun next(): Frame? = latest
}
