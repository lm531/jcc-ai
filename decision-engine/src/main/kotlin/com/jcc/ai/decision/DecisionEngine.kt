package com.jcc.ai.decision

/** 决策引擎：规则 + Beam Search + 蒙特卡洛。每次输出可解释决策。 */
interface DecisionEngine {
    fun decide(state: GameState): Decision
}

data class GameState(
    val round: String = "",
    val gold: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val hp: Int = 100,
    val shop: List<String> = emptyList(),
    val bench: List<String> = emptyList(),
    val board: List<String> = emptyList(),
    val traits: Map<String, Int> = emptyMap(),
    val items: List<String> = emptyList(),
    val winStreak: Int = 0,
    val loseStreak: Int = 0,
    val opponentsHp: List<Int> = emptyList(),
    val orbX: Float = -1f,
    val orbY: Float = -1f
)

data class Candidate(val action: String, val score: Double, val expectedValue: Double, val risk: String, val reason: String)

data class Decision(
    val state: GameState,
    val candidates: List<Candidate>,
    val recommended: Candidate,
    val explanation: String
)
