"""Beam Search + 蒙特卡洛决策（接 sim_min）。"""
import random, copy
from sim_min import shop, power
from real_traits import tiers

def expand(state, rng):
    """枚举动作: 买哪个费用 / 升人口 / 刷新 / 存钱"""
    gold, lvl, team, r = state
    out=[]
    out.append((gold, lvl, dict(team), 'hold'))
    for c in [1,2,3,4,5]:
        if gold>=c: out.append((gold-c, lvl, {**team, c: team.get(c,0)+1}, f'buy{c}'))
    if gold>=4 and lvl<9: out.append((gold-4, lvl+1, dict(team), 'levelup'))
    if gold>=2: out.append((gold-2, lvl, dict(team), 'refresh'))
    return out

# 简化羁绊系数：同费用成堆视为“羁绊/同阵营”加成
def trait_bonus(team):
    b = 1.0
    tot = sum(team.values())
    # 按真实档位：每激活一档 +5%
    for k, n in team.items():
        b += 0.05 * tiers("暗星" if n>=2 else "法官", n)   # 用真实档位示例
    if tot >= 8: b += 0.08
    return b

def evaluate(state, opp_power=0.0):
    gold, lvl, team, r = state
    mine = power(team) * trait_bonus(team)
    # 对手强度：等级/回合越高越强
    enemy = opp_power * (1 + 0.08 * lvl)
    diff = mine - enemy
    return diff*0.5 + gold*0.8 + lvl*12 + min(gold//10,5)*10

def beam_decide(gold, lvl, team, r, width=8, horizon=4, sims=30, seed=1):
    rng=random.Random(seed)
    beam=[(gold, lvl, dict(team), r)]
    for _ in range(horizon):
        cands=[]
        for st in beam: cands += expand(st, rng)
        # 蒙特卡洛：每个动作加噪声打 N 次
        scored=[]
        for st in cands:
            s=0
            for _ in range(sims):
                jitter=1+rng.uniform(-0.08,0.08)
                s+=evaluate(st, opp_power=30.0)*jitter
            scored.append((s/sims, st))
        scored.sort(key=lambda x:-x[0])
        beam=[st for _,st in scored[:width]]
    best=beam[0]
    return dict(score=round(evaluate(best),1), gold=best[0], level=best[1], team=best[2])

if __name__=='__main__':
    r=beam_decide(20, 5, {2:2, 3:1}, 1)
    print('beam+mc decision:', r)
