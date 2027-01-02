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
    private val wxq = WxqAuto(ocr)
    @Volatile var mode = "jcc"
    val bridge: StateBridge by lazy { StateBridge(vision, engine, source) }

    @Volatile var running = false; private set
    @Volatile var frames = 0; @Volatile var ocrMs = 0L
    @Volatile var lastResult: VisionResult? = null
    @Volatile var lastDecision: Decision? = null
    @Volatile var lastError: String? = null
    @Volatile var lastStatus = "未启动"
    @Volatile var autoOps: Boolean = false   // 自动操作开关（默认关）
    @Volatile var enemyCells: List<com.jcc.ai.simulator.SimUnit> = emptyList()
    private var lastOpAt = 0L
    private var lastScoutAt = 0L
    private var scouting = false
    private var scoutStart = 0L
    private var screenW = 0; private var screenH = 0
    fun setScreenSize(w: Int, h: Int) { screenW = w; screenH = h }
    private var th: Thread? = null

    fun start(intervalMs: Long = 120L) {
        if (running) return
        Coords.load(); Coords.ensureFile()
        try { val f = java.io.File("/sdcard/DSH-Go/jcc_mode.txt"); if (f.exists()) mode = f.readText().trim() } catch (_: Throwable) {}
        running = true
        lastStatus = "截图运行中"
        th = Thread {
            while (running) {
                val t0 = System.currentTimeMillis()
                try {
                    if (mode == "wxq") { wxq.screenW = screenW; wxq.screenH = screenH; wxq.tick(); frames++; lastStatus = "万象棋: " + wxq.status; Thread.sleep(120); continue }
                    if (!Sh.alive()) {
                        lastStatus = "Shizuku 未连接"; lastError = "Shizuku 服务未运行"
                        Thread.sleep(intervalMs); continue
                    }
                    if (!Sh.granted()) {
                        lastStatus = "Shizuku 未授权"; lastError = "请授予 Shizuku 权限"
                        Thread.sleep(intervalMs); continue
                    }
                    val dec = bridge.pump()
                    if (scouting) {
                        if (System.currentTimeMillis() - scoutStart > 900L) {
                            val rb = bridge.lastRaw?.board ?: emptyList()
                            if (rb.isNotEmpty()) {
                                enemyCells = rb.mapNotNull { d ->
                                    val nm = d.name ?: return@mapNotNull null
                                    val cost = com.jcc.ai.decision.HeroTraits.cost[nm] ?: 2
                                    com.jcc.ai.simulator.SimUnit(nm, 500 + 200 * cost, 40 + 12 * cost, 0.7f, if (cost >= 4) 3 else 1, d.cell)
                                }
                            }
                            val ma = Coords.get("my_avatar")
                            Sh.tap(ma[0] * screenW, ma[1] * screenH)
                            scouting = false
                            lastScoutAt = System.currentTimeMillis()
                            lastStatus = "自动: 侦察完成 ${enemyCells.size} 个单位"
                        }
                    } else if (bridge.stable.gold > 0 && autoOps) autoAct(bridge.stable)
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
                val sleep = (intervalMs - (System.currentTimeMillis() - t0)).coerceAtLeast(20)
                try { Thread.sleep(sleep) } catch (ie: InterruptedException) { }
            }
            lastStatus = "已停止"
        }.also { it.isDaemon = true; it.name = "jcc-pipeline" }.also { it.start() }
    }

    /** 自动操作：按优先级 捡球 → 买牌 → 升级 → 刷新 → 给装 → 上阵 → 卖牌(备战席满)。 */
    private fun autoAct(st: GameState) {
        if (screenW <= 0 || screenH <= 0) return
        val now = System.currentTimeMillis()
        if (now - lastOpAt < 300L) return
        try {
            if (st.orbX >= 0f && st.orbY >= 0f) {
                Sh.tap(st.orbX * screenW, st.orbY * screenH)
                lastOpAt = now; lastStatus = "自动: 捡球"; return
            }
            if (st.shop.isNotEmpty() && st.gold >= 1) {
                val by = Coords.get("buy")
                Sh.tap(by[0] * screenW, by[1] * screenH); lastOpAt = now
                lastStatus = "自动: 买牌 " + st.shop.first(); return
            }
            if (st.gold >= 4 && st.level in 1..8) {
                val lv = Coords.get("levelup")
                Sh.tap(lv[0] * screenW, lv[1] * screenH); lastOpAt = now
                lastStatus = "自动: 升级"; return
            }
            if (st.shop.isNotEmpty() && st.gold >= 50) {
                val rf = Coords.get("refresh")
                Sh.tap(rf[0] * screenW, rf[1] * screenH); lastOpAt = now
                lastStatus = "自动: 刷新"; return
            }
            if (st.items.isNotEmpty() && st.board.isNotEmpty()) {
                val itm = Coords.get("item"); val bc = Coords.get("board_center")
                Sh.swipe(itm[0] * screenW, itm[1] * screenH, bc[0] * screenW, bc[1] * screenH, 800)
                lastOpAt = now; lastStatus = "自动: 给装 " + st.items.first(); return
            }
            if (st.bench.isNotEmpty()) {
                val b = Coords.get("bench_unit"); val bc = Coords.get("board_center")
                Sh.swipe(b[0] * screenW, b[1] * screenH, bc[0] * screenW, bc[1] * screenH, 800)
                lastOpAt = now; lastStatus = "自动: 上阵 " + st.bench.first(); return
            }
            // 自动站位（BattleSim 选优）：候选布局里挑胜率最高的；对手未知时用自己当镜像
            val rawBoard = bridge.lastRaw?.board ?: emptyList()
            if (st.shop.isEmpty() && rawBoard.isNotEmpty() && rawBoard.size <= 10) {
                val mine = rawBoard.mapNotNull { d ->
                    val nm = d.name ?: return@mapNotNull null
                    val cost = com.jcc.ai.decision.HeroTraits.cost[nm] ?: 2
                    com.jcc.ai.simulator.SimUnit(nm, 500 + 200 * cost, 40 + 12 * cost, 0.7f, if (cost >= 4) 3 else 1, d.cell) to cost
                }
                if (mine.isNotEmpty()) {
                    val units = mine.map { it.first }
                    val enemy = enemyCells.ifEmpty { units }
                    val cells = units.map { it.cell }
                    val cands = ArrayList<List<Int>>()
                    cands.add(cells)
                    // 低费前排 / 高费后排
                    val order = mine.sortedBy { it.second }
                    val lowFront = ArrayList<Int>(); val used = BooleanArray(28)
                    for ((k, x) in order.withIndex()) {
                        val row = if (x.second >= 3) 3 else 0
                        var col = cells[k] % 7
                        var cell = row * 7 + col
                        if (used[cell]) { for (c in 0..6) { val t = row * 7 + c; if (!used[t]) { cell = t; break } } }
                        used[cell] = true; lowFront.add(cell)
                    }
                    cands.add(lowFront)
                    // 随机 12 个布局
                    val rnd = java.util.Random(7)
                    repeat(12) {
                        val u2 = BooleanArray(28); val lay = ArrayList<Int>()
                        for (c in cells) {
                            var cell: Int; var tries = 0
                            do { cell = rnd.nextInt(28); tries++ } while ((u2[cell] || cell in lay) && tries < 40)
                            if (cell in lay) { cell = cells[lay.size]; if (cell in lay) return@repeat }
                            u2[cell] = true; lay.add(cell)
                        }
                        if (lay.size == cells.size) cands.add(lay)
                    }
                    val (best, rate) = com.jcc.ai.simulator.BattleSim.bestLayout(units, enemy, cands, 24)
                    for (i in units.indices) if (i < best.size && units[i].cell != best[i]) {
                        val from = units[i].cell; val to = best[i]
                        Sh.swipe((0.33f + (from % 7) * 0.065f) * screenW, (0.30f + (from / 7) * 0.105f) * screenH,
                            (0.33f + (to % 7) * 0.065f) * screenW, (0.30f + (to / 7) * 0.105f) * screenH, 800)
                        lastOpAt = now; lastStatus = "自动: 站位 ${units[i].name} (胜率 ${"%.0f".format(rate * 100)}%)"; return
                    }
                }
            }
            // 侦察对手：点对手头像切视角，下轮采到棋盘后返回
            if (st.shop.isEmpty() && now - lastScoutAt > 15000L) {
                val oa = Coords.get("opp_avatar")
                Sh.tap(oa[0] * screenW, oa[1] * screenH)
                scouting = true; scoutStart = now; lastScoutAt = now
                lastStatus = "自动: 侦察对手"; return
            }
            if (st.bench.size >= 8) {
                val b = Coords.get("bench_unit"); val se = Coords.get("sell")
                Sh.tap(b[0] * screenW, b[1] * screenH)
                Thread.sleep(250)
                Sh.tap(se[0] * screenW, se[1] * screenH)
                lastOpAt = now; lastStatus = "自动: 卖牌"; return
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
