package com.jcc.ai.state

import com.jcc.ai.vision.FrameSource
import com.jcc.ai.vision.VisionEngine
import com.jcc.ai.vision.VisionResult
import com.jcc.ai.decision.Decision
import com.jcc.ai.decision.DecisionEngine
import com.jcc.ai.decision.GameState

/** 视觉 → 去抖 → GameState → 决策。低置信度/过期结果不覆盖已确认状态。 */
class StateBridge(
    private val vision: VisionEngine,
    private val decision: DecisionEngine,
    var frameSource: FrameSource? = null,
    private val minConfirmFrames: Int = 2,
    private val minConfidence: Float = 0.5f,
    private val staleMs: Long = 5000L
) {
    @Volatile var stable: GameState = GameState()
        private set
    @Volatile var lastRaw: VisionResult? = null
        private set
    @Volatile var lastDecision: Decision? = null
        private set
    var lastError: String? = null
        private set
    private var pending: GameState = GameState()
    private var pendingCount = 0
    private var lastAcceptedAt = 0L

    fun pump(): Decision? {
        val fs = frameSource ?: return null
        val f = fs.next() ?: return null
        val t0 = System.currentTimeMillis()
        val v: VisionResult = try { vision.analyze(f) } catch (t: Throwable) {
            lastError = "识别失败: $t"; lastRaw = null; return null
        }
        lastRaw = v
        val dt = System.currentTimeMillis() - t0
        if (dt > staleMs) { lastError = "识别超时 ${dt}ms"; return null }
        if (v.confidence < minConfidence) { lastError = "低置信度 ${"%.2f".format(v.confidence)}"; return null }
        val candidate = GameState(
            round = v.round ?: stable.round,
            gold = v.gold ?: stable.gold,
            level = v.level ?: stable.level,
            xp = v.xp ?: stable.xp,
            orbX = qOrb(v.orbX ?: stable.orbX),
            orbY = qOrb(v.orbY ?: stable.orbY),
            hp = stable.hp,
            shop = if (v.shop.any { it.name != null }) v.shop.mapNotNull { it.name } else stable.shop,
            bench = v.bench.mapNotNull { it.name },
            board = v.board.mapNotNull { it.name },
            traits = if (v.traits.isNotEmpty()) v.traits else stable.traits,
            items = v.items.mapNotNull { it.name },
            winStreak = stable.winStreak,
            loseStreak = stable.loseStreak,
            opponentsHp = stable.opponentsHp
        )
        if (candidate == pending) pendingCount++ else { pending = candidate; pendingCount = 1 }
        if (pendingCount < minConfirmFrames) return null
        stable = candidate; pendingCount = 0; lastAcceptedAt = System.currentTimeMillis()
        val d = decision.decide(stable)
        lastDecision = d
        return d
    }

    private fun qOrb(f: Float): Float = if (f < 0f) f else Math.round(f * 20f) / 20f

    fun isStale(now: Long = System.currentTimeMillis()): Boolean =
        lastAcceptedAt > 0 && now - lastAcceptedAt > staleMs
}
