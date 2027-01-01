package com.jcc.ai.decision

/** 规则决策引擎：根据金币/等级/血量/商店给建议，带理由和置信度。 */
class RuleDecisionEngine : DecisionEngine {
    override fun decide(state: GameState): Decision {
        val cs = ArrayList<Candidate>()
        val shop = state.shop.filter { it.isNotBlank() }
        if (shop.isNotEmpty() && state.gold >= 3)
            cs.add(Candidate("买 " + shop[0], 0.62, 0.55, "金币会减少", "商店有可买棋子且金币足够"))
        if (state.level < 9 && state.gold >= 4)
            cs.add(Candidate("升级", 0.70, 0.60, "金币降到4以下", "等级低于9且金币≥4"))
        if (state.gold >= 50)
            cs.add(Candidate("刷新商店(D)", 0.55, 0.45, "花2金币", "金币充足可D牌"))
        cs.add(Candidate("存钱吃利息", 0.65, 0.50, "短期战力不涨", "金币越多利息越高"))
        val best = cs.maxByOrNull { it.score } ?: Candidate("存钱", 0.5, 0.5, "无", "无可用信息")
        return Decision(state, cs, best, "基于金币/等级/商店的规则建议")
    }
}
