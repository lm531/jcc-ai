package com.jcc.ai.app

import android.content.Context
import com.jcc.ai.decision.Decision
import com.jcc.ai.decision.GameState
import com.jcc.ai.decision.RuleDecisionEngine
import com.jcc.ai.state.StateBridge
import com.jcc.ai.vision.OnnxOcrModule
import com.jcc.ai.vision.RoiOcrVision
import com.jcc.ai.vision.ShizukuFrameSource
import com.jcc.ai.vision.VisionResult

/** 实时主流程：Shizuku 截图 → OCR → StateBridge 去抖 → GameState → RuleDecisionEngine。 */
class Pipeline(ctx: Context) {
    val ocr: OnnxOcrModule by lazy { OnnxOcrModule(ctx.applicationContext) }
    val source = ShizukuFrameSource()
    val vision: RoiOcrVision by lazy { RoiOcrVision(ocr) }
    val engine = RuleDecisionEngine()
    val bridge: StateBridge by lazy { StateBridge(vision, engine, source) }

    @Volatile var running = false; private set
    @Volatile var frames = 0; @Volatile var ocrMs = 0L
    @Volatile var lastResult: VisionResult? = null
    @Volatile var lastDecision: Decision? = null
    @Volatile var lastError: String? = null
    @Volatile var lastStatus = "未启动"
    private var th: Thread? = null

    fun start(intervalMs: Long = 1200L) {
        if (running) return
        running = true
        lastStatus = "截图运行中"
        th = Thread {
            while (running) {
                val t0 = System.currentTimeMillis()
                try {
                    if (!com.jcc.ai.vision.Sh.alive()) {
                        lastStatus = "Shizuku 未连接"; lastError = "Shizuku 服务未运行"
                        Thread.sleep(intervalMs); continue
                    }
                    if (!com.jcc.ai.vision.Sh.granted()) {
                        lastStatus = "Shizuku 未授权"; lastError = "请授予 Shizuku 权限"
                        Thread.sleep(intervalMs); continue
                    }
                    val dec = bridge.pump()
                    frames++
                    lastResult = bridge.lastRaw
                    lastDecision = dec
                    val e = bridge.lastError
                    if (e != null) lastError = e else lastError = source.lastError
                    lastStatus = if (dec != null) "运行中" else "运行中(等待稳定帧)"
                } catch (t: Throwable) {
                    lastError = "循环异常: $t"
                }
                ocrMs = System.currentTimeMillis() - t0
                val sleep = (intervalMs - (System.currentTimeMillis() - t0)).coerceAtLeast(50)
                try { Thread.sleep(sleep) } catch (ie: InterruptedException) { }
            }
            lastStatus = "已停止"
        }.also { it.isDaemon = true; it.name = "jcc-pipeline" }.also { it.start() }
    }

    fun stop() {
        running = false
        th?.interrupt()
        lastStatus = "已停止"
    }
}

/** 进程级单例：Activity 重建/旋转时保留运行中的线程与状态。 */
object PipelineHolder {
    @Volatile private var inst: Pipeline? = null
    fun get(ctx: Context): Pipeline = inst ?: synchronized(this) {
        inst ?: Pipeline(ctx.applicationContext).also { inst = it }
    }
}
