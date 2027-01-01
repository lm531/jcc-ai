package com.jcc.ai.replay
/** 对局复盘：每回合状态、决策、候选动作、结果、名次、策略版本。 */
data class ReplayRound(val round: Int, val stateJson: String, val decisionJson: String, val result: String)
data class ReplayGame(val id: String, val strategyVersion: String, val rank: Int?, val rounds: List<ReplayRound>)
interface ReplayStore { fun save(g: ReplayGame); fun list(): List<ReplayGame> }
