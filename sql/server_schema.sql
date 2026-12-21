-- MedMinder: CSDL may chu dong bo (SQLite)
CREATE TABLE links(id INTEGER PRIMARY KEY, patient INTEGER NOT NULL,
 relative INTEGER NOT NULL, status TEXT NOT NULL, UNIQUE(patient,relative));
CREATE TABLE sessions(token TEXT PRIMARY KEY, user_id INTEGER NOT NULL,
 expires INTEGER NOT NULL);
CREATE TABLE snapshots(user_id INTEGER NOT NULL, device TEXT NOT NULL,
 payload TEXT NOT NULL, updated INTEGER NOT NULL, PRIMARY KEY(user_id,device));
CREATE TABLE users(id INTEGER PRIMARY KEY, email TEXT UNIQUE NOT NULL,
 name TEXT NOT NULL, salt TEXT NOT NULL, password TEXT NOT NULL);
