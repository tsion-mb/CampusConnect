CREATE TABLE IF NOT EXISTS institutions(
  id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE);
CREATE TABLE IF NOT EXISTS locations(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  institution_id INTEGER NOT NULL DEFAULT 1 REFERENCES institutions(id),
  name TEXT NOT NULL COLLATE NOCASE, category TEXT NOT NULL,
  department TEXT NOT NULL DEFAULT '', description TEXT NOT NULL DEFAULT '',
  landmarks TEXT NOT NULL DEFAULT '', latitude REAL CHECK(latitude BETWEEN -90 AND 90),
  longitude REAL CHECK(longitude BETWEEN -180 AND 180),
  status TEXT NOT NULL DEFAULT 'active' CHECK(status IN ('active','under construction','unavailable')),
  verified INTEGER NOT NULL DEFAULT 0 CHECK(verified IN (0,1)),
  UNIQUE(institution_id, name));
CREATE TABLE IF NOT EXISTS location_aliases(
  location_id INTEGER NOT NULL REFERENCES locations(id) ON DELETE CASCADE,
  alias TEXT NOT NULL COLLATE NOCASE, PRIMARY KEY(location_id, alias));
CREATE TABLE IF NOT EXISTS information(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  institution_id INTEGER NOT NULL DEFAULT 1 REFERENCES institutions(id),
  title TEXT NOT NULL COLLATE NOCASE, keywords TEXT NOT NULL, answer TEXT NOT NULL,
  category TEXT NOT NULL CHECK(category IN ('Academic','Facility','Student Service')),
  source TEXT NOT NULL,
  location_id INTEGER REFERENCES locations(id) ON DELETE SET NULL,
  UNIQUE(institution_id, title, category));
CREATE TABLE IF NOT EXISTS conversations(
  id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL,
  started_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
CREATE TABLE IF NOT EXISTS messages(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  conversation_id INTEGER NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  from_user INTEGER NOT NULL, body TEXT NOT NULL, map_url TEXT,
  sent_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
CREATE TABLE IF NOT EXISTS admin_users(
  id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE,
  salt TEXT NOT NULL, password_hash TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS unanswered_questions(
  id INTEGER PRIMARY KEY AUTOINCREMENT, question TEXT NOT NULL UNIQUE COLLATE NOCASE,
  times_asked INTEGER NOT NULL DEFAULT 1,
  last_asked TEXT NOT NULL DEFAULT (datetime('now','localtime')));
CREATE TABLE IF NOT EXISTS campus_maps(
  id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, version INTEGER NOT NULL,
  asset TEXT NOT NULL, description TEXT NOT NULL DEFAULT '');
CREATE TABLE IF NOT EXISTS settings(key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS calendar_events(
  id INTEGER PRIMARY KEY AUTOINCREMENT, quarter TEXT NOT NULL, code TEXT NOT NULL, title TEXT NOT NULL,
  start_date TEXT NOT NULL, end_date TEXT NOT NULL, tentative TEXT NOT NULL DEFAULT 'no' CHECK(tentative IN ('yes','no')),
  CHECK(end_date >= start_date), UNIQUE(quarter, code));
CREATE TABLE IF NOT EXISTS meal_times(
  id INTEGER PRIMARY KEY AUTOINCREMENT, meal TEXT NOT NULL UNIQUE COLLATE NOCASE,
  start_time TEXT NOT NULL, end_time TEXT NOT NULL, CHECK(end_time > start_time));
CREATE TABLE IF NOT EXISTS questions(
  id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL, text TEXT NOT NULL UNIQUE COLLATE NOCASE,
  text_am TEXT NOT NULL DEFAULT '');
CREATE TABLE IF NOT EXISTS departments(
  id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL UNIQUE, name TEXT NOT NULL,
  description TEXT NOT NULL, source TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS contacts(
  id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL UNIQUE, name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '', email TEXT NOT NULL DEFAULT '', phone TEXT NOT NULL DEFAULT '',
  website TEXT NOT NULL DEFAULT '', location_id INTEGER REFERENCES locations(id) ON DELETE SET NULL);
CREATE TABLE IF NOT EXISTS path_nodes(
  id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL UNIQUE,
  latitude REAL CHECK(latitude BETWEEN -90 AND 90), longitude REAL CHECK(longitude BETWEEN -180 AND 180),
  location_id INTEGER REFERENCES locations(id) ON DELETE CASCADE,
  CHECK(location_id IS NOT NULL OR (latitude IS NOT NULL AND longitude IS NOT NULL)));
CREATE TABLE IF NOT EXISTS path_segments(
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  from_code TEXT NOT NULL REFERENCES path_nodes(code) ON DELETE CASCADE ON UPDATE CASCADE,
  to_code TEXT NOT NULL REFERENCES path_nodes(code) ON DELETE CASCADE ON UPDATE CASCADE,
  kind TEXT NOT NULL CHECK(kind IN ('road','path')),
  enabled TEXT NOT NULL DEFAULT 'yes' CHECK(enabled IN ('yes','no')), note TEXT NOT NULL DEFAULT '',
  CHECK(from_code <> to_code), UNIQUE(from_code, to_code));
