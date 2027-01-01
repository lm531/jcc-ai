import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..'))
from beam_mc import beam_decide
from sim_min import play

def test_beam_decision_returns_valid():
    r = beam_decide(20, 5, {2: 2, 3: 1}, 1)
    assert r['level'] >= 5 and r['gold'] >= 0 and isinstance(r['team'], dict)

def test_match_runs():
    r = play(3, rounds=5)
    assert r['rounds'] == 5 and r['hp'] > 0

def test_sim_reports_counts():
    r = play(0, rounds=15)
    assert 1 <= r['rounds'] <= 15
