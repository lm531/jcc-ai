package com.jcc.ai.state

import com.jcc.ai.vision.FrameSource
import com.jcc.ai.vision.VisionEngine
import com.jcc.ai.vision.VisionResult
import com.jcc.ai.decision.Decision
import com.jcc.ai.decision.DecisionEngine
import com.jcc.ai.decision.GameState

/** 连接视觉与决策：FrameSource → VisionEngine.analyze → 连续帧去抖 → GameState → DecisionEngine.decide */
class StateBridge(
    private val vision: VisionEngine,
    private val decision: DecisionEngine,
    var frameSource: FrameSource? = null,
    private val minConfirmFrames: Int = 2
) {
    @Volatile var stable: GameState = GameState()
        private set
    private var pending: GameState = GameState()
    private var pendingCount: Int = 0
    var lastConfidence: Float = 0f
        private set

    /** 处理一帧；返回去抖确认后的状态对应的决策，未确认时返回 null。 */
    fun pump(): Decision? {
        val f = frameSource?.next() ?: return null
        val v: VisionResult = vision.analyze(f)
        lastConfidence = v.confidence
        val candidate = GameState(
            round = v.round ?: stable.round,
            gold = v.gold ?: stable.gold,
            level = v.level ?: stable.level,
            hp = stable.hp,
            shop = v.shop.mapNotNull { it.name },
            bench = v.bench.mapNotNull { it.name },
            board = v.board.mapNotNull { it.name },
            traits = stable.traits,
            items = v.items.mapNotNull { it.name },
            winStreak = stable.winStreak,
            loseStreak = stable.loseStreak,
            opponentsHp = stable.opponentsHp
        )
        if (candidate == pending) {
            pendingCount++
        } else {
            pending = candidate
            pendingCount = 1
        }
        if (pendingCount < minConfirmFrames) return null
        stable = candidate
        pendingCount = 0
        return decision.decide(stable)
    }
}
