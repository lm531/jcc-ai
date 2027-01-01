package com.jcc.ai.sim

/** 自研抽象自走棋模拟器（经济/刷新/战斗/羁绊；真实规则数据缺失处使用可替换接口）。 */
interface Simulator {
    fun reset(seed: Long): SimState
    fun step(state: SimState, action: SimAction): SimState
    fun runMatch(agentA: Agent, agentB: Agent, seed: Long): MatchResult
}
data class SimState(val round: Int = 1, val gold: Int = 0, val level: Int = 1, val hp: Int = 100,
                    val shop: List<String> = emptyList(), val board: List<String> = emptyList())
sealed class SimAction { object Refresh : SimAction(); object Buy : SimAction(); object LevelUp : SimAction() }
interface Agent { fun act(state: SimState): SimAction }
data class MatchResult(val winner: Int, val rounds: Int)
