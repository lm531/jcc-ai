package com.jcc.ai.simulator

import kotlin.random.Random

/** 棋盘上的单位（简化属性）。cell = row*7+col，row 0 为最前（靠近敌方）。 */
data class SimUnit(
    val name: String,
    val hp: Int,
    val ad: Int,
    val attackSpeed: Float,
    val range: Int,
    val cell: Int,
    val star: Int = 1
)

/**
 * 简化版 TFT 战斗模拟（S17 站位推演用）：
 * 单位按攻速计时输出，优先打最近的敌人，射程不够就朝目标走一格（8 向简化）。
 * 用于评估站位优劣（多次模拟取胜率）。
 */
object BattleSim {
    private const val COLS = 7
    private const val ROWS = 4

    private class Live(val u: SimUnit, var hp: Float, var cd: Float, var x: Int, var y: Int) {
        val alive: Boolean get() = hp > 0f
    }

    private fun rowOf(c: Int) = (c / COLS).coerceIn(0, ROWS - 1)
    private fun colOf(c: Int) = (c % COLS).coerceIn(0, COLS - 1)
    private fun dist(a: Live, b: Live): Int = maxOf(Math.abs(a.x - b.x), Math.abs(a.y - b.y))

    private fun init(team: List<SimUnit>): List<Live> =
        team.map { u -> Live(u, u.hp.toFloat(), 0.2f, colOf(u.cell), rowOf(u.cell)) }

    /** 模拟一场战斗：返回 A 是否赢。 */
    fun fight(a: List<SimUnit>, b: List<SimUnit>, rnd: Random = Random.Default, maxSeconds: Float = 30f): Boolean {
        val as0 = init(a)
        val bs = init(b)
        if (as0.isEmpty()) return false
        if (bs.isEmpty()) return true
        var t = 0f
        while (t < maxSeconds) {
            t += 0.1f
            for (side in listOf(as0, bs)) {
                val foes = if (side === as0) bs else as0
                if (foes.none { it.alive }) return side === as0
                for (u in side) {
                    if (!u.alive) continue
                    u.cd -= 0.1f
                    if (u.cd > 0f) continue
                    val tgt = foes.filter { it.alive }.minByOrNull { dist(u, it) } ?: continue
                    if (dist(u, tgt) <= u.u.range) {
                        tgt.hp -= u.u.ad * (0.8f + rnd.nextFloat() * 0.4f)
                        u.cd = 1f / maxOf(0.2f, u.u.attackSpeed)
                    } else {
                        u.x += (tgt.x - u.x).coerceIn(-1, 1)
                        u.y += (tgt.y - u.y).coerceIn(-1, 1)
                        u.cd = 0.3f
                    }
                }
            }
        }
        val ahp = as0.filter { it.alive }.sumOf { it.hp.toDouble() }
        val bhp = bs.filter { it.alive }.sumOf { it.hp.toDouble() }
        return ahp >= bhp
    }

    /** 多次模拟取 A 方胜率（0~1）。 */
    fun winRate(a: List<SimUnit>, b: List<SimUnit>, trials: Int = 60, seed: Int = 12345): Float {
        val rnd = Random(seed)
        var win = 0
        repeat(trials) { if (fight(a, b, rnd)) win++ }
        return win.toFloat() / trials
    }

    /** 从候选站位（每个 unit 的 cell 列表）里选出胜率最高的。 */
    fun bestLayout(
        team: List<SimUnit>,
        enemies: List<SimUnit>,
        candidates: List<List<Int>>,
        trials: Int = 60
    ): Pair<List<Int>, Float> {
        var best = candidates.firstOrNull() ?: emptyList()
        var bestRate = -1f
        for (cand in candidates) {
            if (cand.size != team.size) continue
            val placed = team.mapIndexed { i, u -> u.copy(cell = cand[i]) }
            val rate = winRate(placed, enemies, trials)
            if (rate > bestRate) { bestRate = rate; best = cand }
        }
        return best to bestRate
    }
}
