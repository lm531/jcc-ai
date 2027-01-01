package com.jcc.ai.vision

import java.nio.ByteBuffer

/** Shizuku 截图帧源：Sh.capture()（screencap -p）→ Bitmap → RGBA Frame。默认帧源。 */
class ShizukuFrameSource : FrameSource {
    @Volatile var lastError: String? = null
        private set
    @Volatile var lastCaptureMs: Long = 0L
        private set
    @Volatile var captureCount: Int = 0
        private set

    override fun next(): Frame? {
        val t0 = System.currentTimeMillis()
        val bmp = try { Sh.capture() } catch (t: Throwable) { lastError = "截屏失败: $t"; null }
        if (bmp == null) {
            if (lastError == null) lastError = "Shizuku 截屏返回空"
            return null
        }
        try {
            val w = bmp.width; val h = bmp.height
            val buf = ByteBuffer.allocate(w * h * 4)
            bmp.copyPixelsToBuffer(buf)
            lastCaptureMs = System.currentTimeMillis() - t0
            captureCount++
            lastError = null
            return Frame(w, h, buf.array(), System.currentTimeMillis())
        } catch (t: Throwable) {
            lastError = "帧转换失败: $t"
            return null
        } finally {
            bmp.recycle()
        }
    }
}
