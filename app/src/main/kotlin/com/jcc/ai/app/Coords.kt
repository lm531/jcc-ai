package com.jcc.ai.app

import org.json.JSONObject
import java.io.File

/** 可编辑点击坐标（归一化 0~1）：/sdcard/DSH-Go/jcc_coords.json，缺省用默认值。 */
object Coords {
    private val defaults: Map<String, FloatArray> = mapOf(
        "levelup" to floatArrayOf(0.08f, 0.88f),
        "buy" to floatArrayOf(0.24f, 0.30f),
        "refresh" to floatArrayOf(0.93f, 0.66f),
        "sell" to floatArrayOf(0.88f, 0.90f),
        "bench_unit" to floatArrayOf(0.28f, 0.88f),
        "item" to floatArrayOf(0.085f, 0.14f),
        "board_center" to floatArrayOf(0.50f, 0.50f),
        "opp_avatar" to floatArrayOf(0.955f, 0.25f),
        "my_avatar" to floatArrayOf(0.955f, 0.92f)
    )
    private val values = defaults.mapValues { it.value.copyOf() }.toMutableMap()

    fun load() {
        try {
            val f = File("/sdcard/DSH-Go/jcc_coords.json")
            if (!f.exists()) return
            val o = JSONObject(f.readText())
            for (k in defaults.keys) {
                val a = o.optJSONArray(k) ?: continue
                if (a.length() >= 2) values[k] = floatArrayOf(a.getDouble(0).toFloat(), a.getDouble(1).toFloat())
            }
        } catch (_: Throwable) { }
    }

    fun get(name: String): FloatArray {
        val d = defaults[name] ?: return floatArrayOf(0.5f, 0.5f)
        val v = values[name] ?: return d
        return if (v.size >= 2) v else d
    }

    fun save() {
        try {
            val o = JSONObject()
            for ((k, v) in values) o.put(k, org.json.JSONArray().put(v[0].toDouble()).put(v[1].toDouble()))
            File("/sdcard/DSH-Go/jcc_coords.json").writeText(o.toString(2))
        } catch (_: Throwable) { }
    }

    /** 若文件不存在，写一份默认值方便手动改。 */
    fun ensureFile() { try { if (!File("/sdcard/DSH-Go/jcc_coords.json").exists()) save() } catch (_: Throwable) { } }
}
