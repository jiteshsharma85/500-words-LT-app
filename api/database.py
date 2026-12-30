import sqlite3
import os

path = os.environ.get("DB_PATH", "progress.db")
db = sqlite3.connect(path, check_same_thread=False)

db.execute("CREATE TABLE IF NOT EXISTS progress (word_id INTEGER PRIMARY KEY, rating TEXT)")
db.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY, username TEXT UNIQUE, password_hash TEXT)")
db.execute("CREATE TABLE IF NOT EXISTS tokens (token TEXT PRIMARY KEY, user_id INTEGER)")

def save_progress(word_id, rating):
    db.execute("INSERT OR REPLACE INTO progress VALUES (?, ?)", (word_id, rating))
    db.commit()

def get_progress():
    rows = []
    # your loop goes here
    for row in db.execute("SELECT * FROM progress"):
        rows.append(row)
    return rows

def save_user(username, password_hash):
    db.execute("INSERT INTO users (username, password_hash) VALUES (?, ?)", (username, password_hash))
    db.commit()

def get_user(username):
    result = db.execute("SELECT * FROM users WHERE username = ?", (username,))
    return result.fetchone()

def save_token(token, user_id):
    db.execute("INSERT INTO tokens (token, user_id) VALUES (?, ?)", (token, user_id))
    db.commit()

def get_token(token):
    result = db.execute("SELECT * FROM tokens WHERE token = ?", (token,))
    return result.fetchone()