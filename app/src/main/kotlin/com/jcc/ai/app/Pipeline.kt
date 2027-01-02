package com.jcc.ai.app

import android.content.Context
import com.jcc.ai.decision.Decision
import com.jcc.ai.decision.GameState
import com.jcc.ai.decision.RuleDecisionEngine
import com.jcc.ai.state.StateBridge
import com.jcc.ai.vision.OnnxOcrModule
import com.jcc.ai.vision.RoiOcrVision
import com.jcc.ai.vision.Sh
import com.jcc.ai.vision.ShizukuFrameSource
import com.jcc.ai.vision.VisionResult

/** 实时主流程：Shizuku 截图 → OCR → StateBridge 去抖 → GameState → RuleDecisionEngine。 */
class Pipeline(ctx: Context) {
    val ocr: OnnxOcrModule by lazy { OnnxOcrModule(ctx.applicationContext) }
    val source = ShizukuFrameSource()
    val vision: RoiOcrVision by lazy { RoiOcrVision(ocr, com.jcc.ai.vision.TemplateItemDetector(ctx.applicationContext), ctx.applicationContext) }
    val engine = RuleDecisionEngine()
    val bridge: StateBridge by lazy { StateBridge(vision, engine, source) }

    @Volatile var running = false; private set
    @Volatile var frames = 0; @Volatile var ocrMs = 0L
    @Volatile var lastResult: VisionResult? = null
    @Volatile var lastDecision: Decision? = null
    @Volatile var lastError: String? = null
    @Volatile var lastStatus = "未启动"
    @Volatile var autoOps: Boolean = false   // 自动操作开关（默认关）
    private var lastOpAt = 0L
    private var screenW = 0; private var screenH = 0
    fun setScreenSize(w: Int, h: Int) { screenW = w; screenH = h }
    private var th: Thread? = null

    fun start(intervalMs: Long = 1200L) {
        if (running) return
        Coords.load(); Coords.ensureFile()
        running = true
        lastStatus = "截图运行中"
        th = Thread {
            while (running) {
                val t0 = System.currentTimeMillis()
                try {
                    if (!Sh.alive()) {
                        lastStatus = "Shizuku 未连接"; lastError = "Shizuku 服务未运行"
                        Thread.sleep(intervalMs); continue
                    }
                    if (!Sh.granted()) {
                        lastStatus = "Shizuku 未授权"; lastError = "请授予 Shizuku 权限"
                        Thread.sleep(intervalMs); continue
                    }
                    val dec = bridge.pump()
                    if (dec == null && bridge.stable.gold > 0 && autoOps) autoAct(bridge.stable)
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

    /** 自动操作：只做最低风险的两件事（升级/买第一张），坐标按 2688x1216 比例换算。 */
    private fun autoAct(st: GameState) {
        if (screenW <= 0 || screenH <= 0) return
        val now = System.currentTimeMillis()
        if (now - lastOpAt < 2000L) return
        try {
            // 捡球：画面里有黄色球就点它
            if (st.orbX >= 0f && st.orbY >= 0f) {
                Sh.tap(st.orbX * screenW, st.orbY * screenH)
                lastOpAt = now; lastStatus = "自动: 捡球"; return
            }
            // 上阵：把备战席第一格拖到棋盘中心
            if (st.shop.isEmpty() && st.board.isEmpty() && st.gold >= 0 && now - lastOpAt > 3000L) {
                val b = Coords.get("bench_unit"); val bc = Coords.get("board_center")
                Sh.swipe(b[0] * screenW, b[1] * screenH, bc[0] * screenW, bc[1] * screenH, 300)
                lastOpAt = now; lastStatus = "自动: 上阵"; return
            }
            // 卖牌：金币少时点备战席一格打开详情面板 → 点 🗑 出售按钮（0.88,0.90）
            if (st.gold <= 4 && st.level in 1..8) {
                val b = Coords.get("bench_unit"); val se = Coords.get("sell")
                Sh.tap(b[0] * screenW, b[1] * screenH)
                Thread.sleep(250)
                Sh.tap(se[0] * screenW, se[1] * screenH)
                lastOpAt = now; lastStatus = "自动: 卖牌"; return
            }
            // 有装备且有棋子 → 把第一格装备拖给英雄（棋盘中心）
            if (st.items.isNotEmpty() && st.board.isNotEmpty()) {
                val itm = Coords.get("item"); val bc = Coords.get("board_center")
                Sh.swipe(itm[0] * screenW, itm[1] * screenH, bc[0] * screenW, bc[1] * screenH, 300)
                lastOpAt = now; lastStatus = "自动: 给装 " + st.items.first(); return
            }
            // 商店开着且金币足够 → 刷新
            if (st.shop.isNotEmpty() && st.gold >= 6) {
                val rf = Coords.get("refresh")
                Sh.tap(rf[0] * screenW, rf[1] * screenH)
                lastOpAt = now; lastStatus = "自动: 刷新"; return
            }
            if (st.gold >= 4 && st.level in 1..8) {
                val lv = Coords.get("levelup")
                Sh.tap(lv[0] * screenW, lv[1] * screenH); lastOpAt = now
                lastStatus = "自动: 升级"; return
            }
            if (st.shop.isNotEmpty() && st.gold >= 1) {
                val by = Coords.get("buy")
                Sh.tap(by[0] * screenW, by[1] * screenH); lastOpAt = now
                lastStatus = "自动: 买牌 " + st.shop.first()
            }
        } catch (t: Throwable) { lastError = "自动操作失败: $t" }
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
