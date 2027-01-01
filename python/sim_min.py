import random, json, math
COSTS={1:0.45,2:0.33,3:0.20,4:0.02,5:0.0}
def shop(lvl):
    p={8:[0.18,0.25,0.32,0.22,0.03],7:[0.19,0.30,0.35,0.15,0.01],6:[0.30,0.40,0.25,0.05,0],5:[0.45,0.33,0.20,0.02,0]}.get(lvl,[0.19,0.30,0.35,0.15,0.01])
    return random.choices([1,2,3,4,5],weights=p,k=5)
def power(team): return sum(c*20*(1.3**(s-1)) for c,s in team.items())
def play(seed, rounds=15):
    random.seed(seed); gold=0; lvl=3; hp=100; team={}; streak=0; log=[]
    for r in range(rounds):
        gold+=5+min(5,gold//10)
        s=shop(lvl)
        # greedy: 买能买的最高费，不破50利息(接近)
        for cost in sorted(s,reverse=True):
            if gold>=50 or (r<5 and gold>=cost): gold-=cost; team[cost]=team.get(cost,0)+1; break
        if gold>=4 and lvl<9 and (r>=5 or gold>=50): gold-=4; lvl+=1
        if gold>=6 and r>=6: gold-=2; s=shop(lvl)
        if gold>=4 and lvl>=7: gold-=4; s=shop(lvl)
        enemy=random.choice([1,2,3,4,5]); win=power(team)>=enemy*30
        streak = streak+1 if win else 0
        hp += 2 if win else -enemy*2
        log.append(dict(round=r+1,gold=gold,lvl=lvl,team=dict(team),hp=hp,win=win))
        if hp<=0: break
    return dict(seed=seed,hp=hp,rounds=len(log),rank=8 if hp<=0 else 4, log=log[-3:])
if __name__=='__main__':
    res=[play(i) for i in range(100)]
    wins=sum(1 for r in res if r['hp']>0)
    print('matches',len(res),'survived',wins,'avg_rounds',round(sum(r['rounds'] for r in res)/len(res),2))
    print(json.dumps(res[0],ensure_ascii=False)[:300])
