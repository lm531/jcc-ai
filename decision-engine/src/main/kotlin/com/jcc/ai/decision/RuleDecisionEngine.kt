package com.jcc.ai.decision

/** 规则决策引擎：根据金币/等级/血量/商店给建议，带理由和置信度。 */
class RuleDecisionEngine : DecisionEngine {
    override fun decide(state: GameState): Decision {
        val cs = ArrayList<Candidate>()
        val shop = state.shop.filter { it.isNotBlank() }
        if (shop.isNotEmpty() && state.gold >= 1) {
            // 按羁绊评分选牌：费用 + 与商店其它牌/场上英雄的羁绊重合
            var pick = shop[0]; var pickScore = -1
            for (c in shop) {
                var sc = (HeroTraits.cost[c] ?: 1) * 2
                for (o in shop) if (o != c) sc += HeroTraits.shared(c, o) * 3
                for (b in state.board) sc += HeroTraits.shared(c, b) * 4
                if (sc > pickScore) { pickScore = sc; pick = c }
            }
            cs.add(Candidate("买 " + pick, 0.62, 0.55, "金币会减少", "羁绊评分 $pickScore 最高（商店+场上）"))
        }
        if (state.level < 9 && state.gold >= 4) {
            val after = state.gold - 4
            if (after / 10 >= state.gold / 10)
                cs.add(Candidate("升级", 0.70, 0.60, "金币降到4以下", "等级低于9且金币≥4"))
            else
                cs.add(Candidate("先不升级(会掉利息)", 0.55, 0.50, "等级暂时不涨", "花 4 金会让利息从 ${state.gold/10} 掉到 ${after/10}"))
        }
        if (state.gold >= 50)
            cs.add(Candidate("刷新商店(D)", 0.55, 0.45, "花2金币", "金币充足可D牌"))
        cs.add(Candidate("存钱吃利息", 0.65, 0.50, "短期战力不涨", "金币越多利息越高"))
        val its = state.items
        outer@ for (i in its.indices) for (j in i + 1 until its.size) {
            val r = ItemData.combine(its[i], its[j])
            if (r != null) { cs.add(Candidate("合成 $r", 0.72, 0.60, "消耗两件基础件", "${its[i]} + ${its[j]} -> $r")); break@outer }
        }
        if (its.isNotEmpty() && state.board.isNotEmpty())
            cs.add(Candidate("装备给主C: " + its.first(), 0.60, 0.55, "装备被占用", "把 ${its.first()} 装到棋盘核心英雄"))
        // 经济规则：每 10 金 1 利息，封顶 5（50 金）；血量 <=40 时 D 牌保命
        val interest = minOf(5, state.gold / 10)
        if (state.hp <= 40)
            cs.add(Candidate("D牌找战力(血量危险)", 0.75, 0.65, "金币会花光", "血量 ${state.hp}<=40，用利息换战力"))
        else if (state.gold >= 50)
            cs.add(Candidate("存钱吃利息(已满 5 利息)", 0.80, 0.70, "短期战力不涨", "金币 ${state.gold}>=50，利息上限 5；超出 50 的部分该花"))
        else
            cs.add(Candidate("存钱吃利息($interest/5)", 0.70, 0.60, "短期战力不涨", "每 10 金 1 利息，目标 50 金"))
        val best = cs.maxByOrNull { it.score } ?: Candidate("存钱", 0.5, 0.5, "无", "无可用信息")
        return Decision(state, cs, best, "基于金币/等级/商店的规则建议")
    }
}
