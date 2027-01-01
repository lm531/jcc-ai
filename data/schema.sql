CREATE TABLE IF NOT EXISTS patch(id TEXT PRIMARY KEY, released_at TEXT, note TEXT);
CREATE TABLE IF NOT EXISTS champion(id TEXT, patch TEXT, name TEXT, cost INT, traits TEXT, skill TEXT, source TEXT, PRIMARY KEY(id, patch));
CREATE TABLE IF NOT EXISTS trait(id TEXT, patch TEXT, name TEXT, thresholds TEXT, effect TEXT, source TEXT, PRIMARY KEY(id, patch));
CREATE TABLE IF NOT EXISTS item(id TEXT, patch TEXT, name TEXT, recipe TEXT, effect TEXT, source TEXT, PRIMARY KEY(id, patch));
CREATE TABLE IF NOT EXISTS augment(id TEXT, patch TEXT, name TEXT, effect TEXT, source TEXT, PRIMARY KEY(id, patch));
CREATE TABLE IF NOT EXISTS lineup(id TEXT, patch TEXT, name TEXT, champions TEXT, source TEXT, PRIMARY KEY(id, patch));
CREATE TABLE IF NOT EXISTS replay_game(id TEXT PRIMARY KEY, strategy_version TEXT, rank INT, created_at TEXT);
CREATE TABLE IF NOT EXISTS replay_round(game_id TEXT, round INT, state_json TEXT, decision_json TEXT, result TEXT);
