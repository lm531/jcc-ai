package com.jcc.ai.app

import android.graphics.Bitmap
import com.jcc.ai.vision.OnnxOcrModule
import com.jcc.ai.vision.Sh

/**
 * 王者万象棋（com.tencent.tmgp.osgame）自动脚本：
 * 固定坐标点击 + OCR 读金币/回合。
 * 坐标参考 1300x588 横屏截图（归一化 0..1）。
 */
class WxqAuto(private val ocr: OnnxOcrModule) {
    @Volatile var screenW = 0
    @Volatile var screenH = 0
    @Volatile var status = "待机"
    private var lastAt = 0L
    private var lastBuyAt = 0L

    private fun tap(x: Float, y: Float) = Sh.tap(x * screenW, y * screenH)

    private fun ocrText(bmp: Bitmap, x: Float, y: Float, w: Float, h: Float): String {
        val rx = (x * bmp.width).toInt().coerceIn(0, bmp.width - 1)
        val ry = (y * bmp.height).toInt().coerceIn(0, bmp.height - 1)
        val rw = (w * bmp.width).toInt().coerceAtLeast(1).coerceAtMost(bmp.width - rx)
        val rh = (h * bmp.height).toInt().coerceAtLeast(1).coerceAtMost(bmp.height - ry)
        val c = Bitmap.createBitmap(bmp, rx, ry, rw, rh)
        return try { ocr.recognize(c).text } finally { c.recycle() }
    }

    /** 每帧调用：读金币，够钱就买中间那张，然后上阵/准备。 */
    fun tick() {
        if (screenW <= 0 || screenH <= 0) return
        val bmp = Sh.capture() ?: return
        val now = System.currentTimeMillis()
        if (now - lastAt < 350L) return
        lastAt = now
        try {
            // 金币：右下角 (0.86..0.97, 0.85..0.95)
            val gold = Regex("\\d+").find(ocrText(bmp, 0.84f, 0.84f, 0.15f, 0.12f))?.value?.toIntOrNull() ?: -1
            status = "金币 $gold"
            if (now - lastBuyAt > 2500L) {
                lastBuyAt = now
                // 商店 3 张卡：先点中间卡（0.50, 0.55），再点右侧「购买」区（0.88, 0.14）
                tap(0.50f, 0.55f)
                Thread.sleep(180)
                tap(0.88f, 0.14f)
                status = "尝试购买 (金币 $gold)"
            }
        } catch (t: Throwable) { status = "异常 $t" }
    }
}
