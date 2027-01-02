package com.jcc.ai.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/** 装备栏图标识别：裁切格子与 assets/items 模板做 16x16 灰度比对。 */
class TemplateItemDetector(private val ctx: Context) {
    private val templates = ArrayList<Pair<String, IntArray>>()

    init {
        try {
            val names = ctx.assets.list("items") ?: emptyArray()
            for (n in names) {
                if (!n.endsWith(".png")) continue
                val bmp = ctx.assets.open("items/$n").use { BitmapFactory.decodeStream(it) } ?: continue
                templates.add(n.removeSuffix(".png") to thumb(bmp))
                bmp.recycle()
            }
        } catch (_: Throwable) { }
    }

    fun ready() = templates.isNotEmpty()

    private fun thumb(b: Bitmap, n: Int = 16): IntArray {
        val s = Bitmap.createScaledBitmap(b, n, n, true)
        val px = IntArray(n * n); s.getPixels(px, 0, n, 0, 0, n, n)
        if (s !== b) s.recycle()
        for (i in px.indices) {
            val p = px[i]
            px[i] = (((p shr 16) and 255) + ((p shr 8) and 255) + (p and 255)) / 3
        }
        return px
    }

    /** 返回最高相似度模板名与平均像素差。 */
    fun best(crop: Bitmap): Pair<String?, Int> {
        if (templates.isEmpty()) return null to Int.MAX_VALUE
        val t = thumb(crop)
        var name: String? = null; var bestD = Int.MAX_VALUE
        for ((n, tp) in templates) {
            var d = 0
            for (i in tp.indices) d += Math.abs(tp[i] - t[i])
            d /= tp.size
            if (d < bestD) { bestD = d; name = n }
        }
        return name to bestD
    }
}
