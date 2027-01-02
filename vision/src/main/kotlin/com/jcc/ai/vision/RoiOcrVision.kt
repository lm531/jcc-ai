package com.jcc.ai.vision

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/** 真实画面识别：对全屏 Frame 按 ROI 裁切后跑 PP-OCR，识别商店五卡/金币/等级/回合。 */
class RoiOcrVision(private val ocr: OnnxOcrModule, private val items: TemplateItemDetector? = null, private val ctx: android.content.Context? = null) : VisionEngine {
    private val ocrCache = HashMap<String, Pair<Long, OcrResult>>()
    private var heroCache: List<Pair<String, IntArray>> = emptyList()
    private var heroCacheStamp: Long = -1L

    override fun start(capture: FrameSource): Boolean = true
    override fun stop() {}

    private fun thumb16(b: Bitmap): IntArray {
        val sm = Bitmap.createScaledBitmap(b, 16, 16, true)
        val px = IntArray(256); sm.getPixels(px, 0, 16, 0, 0, 16, 16); sm.recycle()
        for (k in px.indices) { val p = px[k]; px[k] = (((p shr 16) and 255) + ((p shr 8) and 255) + (p and 255)) / 3 }
        return px
    }

    private fun heroTemplates(): List<Pair<String, IntArray>> {
        val dir = ctx?.getExternalFilesDir("hero_templates") ?: return emptyList()
        if (!dir.exists()) return emptyList()
        val st = dir.lastModified()
        if (st == heroCacheStamp) return heroCache
        val tpl = ArrayList<Pair<String, IntArray>>()
        dir.listFiles()?.forEach { f ->
            if (f.name.endsWith(".png")) {
                val b = BitmapFactory.decodeFile(f.absolutePath)
                if (b != null) { tpl.add(f.name.removeSuffix(".png") to thumb16(b)); b.recycle() }
            }
        }
        heroCache = tpl; heroCacheStamp = st
        return tpl
    }

    private fun hashBitmap(b: Bitmap): Long {
        val w = b.width; val h = b.height
        val sx = maxOf(1, w / 24); val sy = maxOf(1, h / 24)
        var hsh = 1125899906842597L
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) { hsh = 31 * hsh + (b.getPixel(x, y) and 0xFFFFFF); x += sx }
            y += sy
        }
        return hsh
    }

    override fun analyze(frame: Frame): VisionResult {
        val bmp = frame.toBitmap()
        val W = bmp.width; val H = bmp.height
        var confSum = 0f; var confN = 0
        fun read(fx: Float, fy: Float, fw: Float, fh: Float): OcrResult {
            val x = (fx * W).toInt().coerceIn(0, W - 1)
            val y = (fy * H).toInt().coerceIn(0, H - 1)
            val w = (fw * W).toInt().coerceAtLeast(1).coerceAtMost(W - x)
            val h = (fh * H).toInt().coerceAtLeast(1).coerceAtMost(H - y)
            val c = Bitmap.createBitmap(bmp, x, y, w, h)
            val key = "$fx,$fy,$fw,$fh"
            val hs = hashBitmap(c)
            val hit = ocrCache[key]
            val r: OcrResult = if (hit != null && hit.first == hs) { c.recycle(); hit.second }
                else { try { val rr = ocr.recognize(c); ocrCache[key] = hs to rr; rr } finally { c.recycle() } }
            confSum += r.confidence; confN++
            return r
        }
        val cardXs = floatArrayOf(0.175f, 0.330f, 0.478f, 0.648f, 0.800f)
        val shop = ArrayList<CardDetect>()
        var maxConf = 0f
        for (i in cardXs.indices) {
            val r = read(cardXs[i], 0.395f, 0.135f, 0.080f)
            val ok = r.confidence >= 0.5f
            val nm = if (ok) r.text.trim().ifEmpty { null } else null
            if (ok && r.confidence > maxConf) maxConf = r.confidence
            shop.add(CardDetect(i, nm, null, r.confidence))
        }
        val g = read(0.90f, 0.84f, 0.09f, 0.11f)
        val lv = read(0.085f, 0.88f, 0.045f, 0.09f)
        val rd = read(0.37f, 0.0f, 0.08f, 0.055f)
        val xpR = read(0.03f, 0.72f, 0.055f, 0.07f)
        // 画面类型判定：5 个卡位中 ≥2 个高置信度名称 → 商店画面
        // 英雄头像模板：商店里读出卡名后，裁卡面存成模板（同名只存一次）
        try {
            val dir = ctx?.getExternalFilesDir("hero_templates")
            if (dir != null) {
                if (!dir.exists()) dir.mkdirs()
                for ((i, c) in shop.withIndex()) {
                    val nm = c.name ?: continue
                    if (c.confidence < 0.6f) continue
                    val f = java.io.File(dir, nm.replace('/', '_') + ".png")
                    if (f.exists()) continue
                    val cx = (cardXs[i] * W).toInt(); val cw = (0.135f * W).toInt().coerceAtMost(W - cx)
                    val cy = (0.05f * H).toInt(); val ch = (0.35f * H).toInt().coerceAtMost(H - cy)
                    val cb = Bitmap.createBitmap(bmp, cx, cy, cw, ch)
                    java.io.FileOutputStream(f).use { cb.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    cb.recycle()
                }
            }
        } catch (_: Throwable) { }
        val shopOpen = shop.count { it.name != null } >= 2
        if (!shopOpen) { for (k in shop.indices) shop[k] = shop[k].copy(name = null) }
        // 捡球：找画面里的黄色金币球（颜色聚类，粗略取质心）
        var orbX: Float? = null; var orbY: Float? = null
        try {
            val sw = 64; val sh = 36
            val sb = Bitmap.createScaledBitmap(bmp, sw, sh, true)
            val px = IntArray(sw * sh); sb.getPixels(px, 0, sw, 0, 0, sw, sh); sb.recycle()
            var sx = 0f; var sy = 0f; var cnt = 0
            for (yy in 0 until sh) for (xx in 0 until sw) {
                val p = px[yy * sw + xx]
                val rr = (p shr 16) and 255; val gg = (p shr 8) and 255; val bb = p and 255
                if (rr > 190 && gg > 150 && bb < 90) { sx += xx; sy += yy; cnt++ }
            }
            if (cnt >= 2) { orbX = sx / cnt / sw; orbY = sy / cnt / sh }
        } catch (_: Throwable) { }
        // 左侧羁绊列：6 条横条 OCR，抓 名字 + 数字
        val traitMap = HashMap<String, Int>()
        try {
            for (i in 0 until 6) {
                val rr = read(0.03f, 0.06f + i * 0.075f, 0.14f, 0.07f)
                val m = Regex("([\\u4e00-\\u9fff]{2,6}).*?(\\d+)").find(rr.text)
                if (m != null) traitMap[m.groupValues[1]] = m.groupValues[2].toIntOrNull() ?: 1
            }
        } catch (_: Throwable) { }
        // 备战席头像匹配（模板来自商店卡面存下的 hero_templates/*.png）
        val benchList = ArrayList<UnitDetect>()
        try {
            val tpl = heroTemplates()
            if (tpl.isNotEmpty()) {
                    for (i in 0 until 9) {
                        val bx = ((0.20f + i * 0.074f) * W).toInt(); val bw = (0.07f * W).toInt().coerceAtMost(W - bx)
                        val by = (0.80f * H).toInt(); val bh = (0.12f * H).toInt().coerceAtMost(H - by)
                        if (bw <= 0 || bh <= 0) continue
                        val cb = Bitmap.createBitmap(bmp, bx, by, bw, bh)
                        val c = thumb16(cb); cb.recycle()
                        var bn: String? = null; var bd = Int.MAX_VALUE
                        for ((nm, tp) in tpl) {
                            var d = 0; for (k in tp.indices) d += Math.abs(tp[k] - c[k]); d /= tp.size
                            if (d < bd) { bd = d; bn = nm }
                        }
                        if (bn != null && bd <= 28) benchList.add(UnitDetect(i, bn, 1f - bd / 255f))
                    }
            }
        } catch (_: Throwable) { }
        // 棋盘英雄匹配：4 行 × 7 列格子
        val boardList = ArrayList<UnitDetect>()
        try {
            val tpl2 = heroTemplates()
            if (tpl2.isNotEmpty()) {
                    for (row in 0 until 4) for (col in 0 until 7) {
                        val bx = ((0.30f + col * 0.065f) * W).toInt()
                        val by = ((0.28f + row * 0.105f) * H).toInt()
                        val bw = (0.06f * W).toInt().coerceAtMost(W - bx)
                        val bh = (0.09f * H).toInt().coerceAtMost(H - by)
                        if (bw <= 0 || bh <= 0) continue
                        val cb = Bitmap.createBitmap(bmp, bx, by, bw, bh)
                        val c = thumb16(cb); cb.recycle()
                        var bn: String? = null; var bd = Int.MAX_VALUE
                        for ((nm, tp) in tpl2) {
                            var d = 0; for (k in tp.indices) d += Math.abs(tp[k] - c[k]); d /= tp.size
                            if (d < bd) { bd = d; bn = nm }
                        }
                        if (bn != null && bd <= 28) boardList.add(UnitDetect(row * 7 + col, bn, 1f - bd / 255f))
                    }
            }
        } catch (_: Throwable) { }
        val itemList = ArrayList<ItemDetect>()
        items?.let { det ->
            for (i in 0..2) {
                val ix = (0.062f * W).toInt(); val iy = ((0.085f + i * 0.115f) * H).toInt()
                val iw = (0.041f * W).toInt().coerceAtLeast(1); val ih = (0.11f * H).toInt().coerceAtLeast(1)
                if (ix + iw <= W && iy + ih <= H) {
                    val c = Bitmap.createBitmap(bmp, ix, iy, iw, ih)
                    val (nm, d) = det.best(c); c.recycle()
                    if (nm != null && d <= 40) itemList.add(ItemDetect(i, nm, (1f - d / 255f)))
                }
            }
        }
        bmp.recycle()
        val conf = maxOf(maxConf, if (confN == 0) 0f else confSum / confN)
        return VisionResult(
            shop = shop,
            bench = benchList,
            board = boardList,
            items = itemList,
            gold = parseInt(g.text), level = parseInt(lv.text),
            xp = xpR.text.substringBefore('/').filter { it.isDigit() }.toIntOrNull(),
            traits = traitMap,
            orbX = orbX, orbY = orbY,
            round = Regex("[0-9]+\\s*-\\s*[0-9]+").find(rd.text)?.value?.replace(" ", "")
                ?: rd.text.trim().ifEmpty { null },
            confidence = conf, timestampMs = System.currentTimeMillis()
        )
    }

    private fun parseInt(s: String): Int? = s.filter { it.isDigit() }.toIntOrNull()
}
