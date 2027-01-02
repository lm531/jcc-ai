package com.jcc.ai.vision

/** 视觉识别引擎接口。实现: MediaProjection 截屏 + OpenCV + OCR + ONNX 检测。 */
interface VisionEngine {
    fun start(capture: FrameSource): Boolean
    fun stop()
    fun analyze(frame: Frame): VisionResult
}

interface FrameSource { fun next(): Frame? }
data class Frame(val width: Int, val height: Int, val rgba: ByteArray, val timestampMs: Long)
data class VisionResult(
    val shop: List<CardDetect> = emptyList(),
    val bench: List<UnitDetect> = emptyList(),
    val board: List<UnitDetect> = emptyList(),
    val items: List<ItemDetect> = emptyList(),
    val gold: Int? = null,
    val level: Int? = null,
    val round: String? = null,
    val xp: Int? = null,
    val traits: Map<String, Int> = emptyMap(),
    val orbX: Float? = null,
    val orbY: Float? = null,
    val confidence: Float = 0f,
    val timestampMs: Long = System.currentTimeMillis()
)
data class CardDetect(val slot: Int, val name: String?, val cost: Int?, val confidence: Float)
data class UnitDetect(val cell: Int, val name: String?, val confidence: Float)
data class ItemDetect(val slot: Int, val name: String?, val confidence: Float)
