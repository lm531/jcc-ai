package com.jcc.ai.vision

import android.content.Context
import android.graphics.Bitmap
import java.io.InputStream
import ai.onnxruntime.*
import kotlin.math.exp
import kotlin.math.roundToInt

/** OCR 结果：文字、坐标(x,y,w,h)、置信度、时间戳。 */
data class OcrResult(
    val text: String,
    val confidence: Float,
    val x: Int = 0, val y: Int = 0, val w: Int = 0, val h: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

@Throws(IllegalStateException::class)
fun Frame.toBitmap(): Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
    it.copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(rgba))
}

/** OCR 接口：真实截图裁切后的区域 → 识别文字。 */
interface OcrModule {
    fun recognize(region: Frame, digitsOnly: Boolean = false): OcrResult
}

/** PP-OCR rec (ONNX Runtime Android)：高度 48，BGR 归一化 [-1,1]，CTC 贪心解码。 */
class OnnxOcrModule(
    private val ctx: Context,
    private val modelAsset: String = "ch_PP-OCRv4_rec_infer.onnx",
    private val keysAsset: String = "ocr_keys.txt"
) : OcrModule {
    /** 预处理模式：ASPECT_DYNAMIC=高48/宽按比例（Mode B，已验证）；FIXED_320=旧逻辑（对照用）。 */
    enum class PreprocessMode { ASPECT_DYNAMIC, FIXED_320 }
    var preprocessMode: PreprocessMode = PreprocessMode.ASPECT_DYNAMIC

    private val env: OrtEnvironment by lazy { OrtEnvironment.getEnvironment() }
    private var session: OrtSession? = null
    private var inputName: String = ""
    private var keys: List<String> = emptyList()
    var loadError: String? = null
        private set

    init {
        try {
            val model = readAsset(modelAsset)
            keys = readAssetText(keysAsset).lines().filter { it.isNotEmpty() }
            val opt = OrtSession.SessionOptions().apply { setIntraOpNumThreads(2); setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT) }
            session = env.createSession(model, opt)
            inputName = session!!.inputNames.first()
        } catch (t: Throwable) {
            loadError = "OCR 模型加载失败: $t"
        }
    }

    private fun readAsset(name: String): ByteArray {
        val is0: InputStream = ctx.assets.open(name)
        return is0.use { it.readBytes() }
    }
    private fun readAssetText(name: String) = String(readAsset(name), Charsets.UTF_8)

    override fun recognize(region: Frame, digitsOnly: Boolean): OcrResult {
        val s = session ?: return OcrResult("", 0f).also { throw IllegalStateException(loadError ?: "OCR 未初始化") }
        val bmp = region.toBitmap()
        return recognize(bmp)
    }

    fun recognize(bmp: Bitmap): OcrResult {
        val s = session ?: throw IllegalStateException(loadError ?: "OCR 未初始化")
        val W = bmp.width
        val H = bmp.height
        if (W <= 0 || H <= 0) throw IllegalArgumentException("空 Bitmap: ${W}x${H}")
        val rh = 48
        val rw = when (preprocessMode) {
            PreprocessMode.FIXED_320 -> 320
            PreprocessMode.ASPECT_DYNAMIC -> maxOf(16, (W * 48f / H).roundToInt())
        }
        if (rw <= 0 || rw > 4096) throw IllegalStateException("模型不支持的输入宽度: rw=$rw (源 ${W}x$H)")
        val scaled = Bitmap.createScaledBitmap(bmp, rw, rh, true)
        val px = IntArray(rw * rh); scaled.getPixels(px, 0, rw, 0, 0, rw, rh)
        val data = java.nio.FloatBuffer.allocate(3 * rh * rw)
        // BGR, normalized to [-1,1]
        for (c in 0..2) for (y in 0..rh-1) for (x in 0..rw-1) {
            val p = px[y * rw + x]
            val ch = when (c) { 0 -> p and 255; 1 -> (p shr 8) and 255; else -> (p shr 16) and 255 }
            data.put(((ch / 255f) - 0.5f) / 0.5f)
        }
        data.rewind()
        val shape = longArrayOf(1, 3, rh.toLong(), rw.toLong())
        val tensor = OnnxTensor.createTensor(env, data, shape)
        val result = s.run(mapOf(inputName to tensor))
        val ov = result.get(0) as OnnxTensor
        @Suppress("UNCHECKED_CAST")
        val arr = ov.value as Array<Array<FloatArray>>
        val T = arr[0].size
        val C = arr[0][0].size
        result.close()
        tensor.close()
        val sb = StringBuilder(); var confSum = 0f; var confN = 0; var prev = -1
        for (t in 0 until T) {
            var best = 0; var bv = -1e9f
            for (c in 0 until C) { val v = arr[0][t][c]; if (v > bv) { bv = v; best = c } }
            if (best != 0 && best != prev && best - 1 < keys.size) {
                sb.append(keys[best - 1]); confSum += bv; confN++
            }
            prev = best
        }
        return OcrResult(sb.toString(), if (confN == 0) 0f else confSum / confN,
            bmp.width, bmp.height, 0, 0, System.currentTimeMillis())
    }
}
