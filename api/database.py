import sqlite3
import os

path = os.environ.get("DB_PATH", "progress.db")
db = sqlite3.connect(path, check_same_thread=False)

db.execute("CREATE TABLE IF NOT EXISTS progress (word_id INTEGER PRIMARY KEY, rating TEXT)")

def save_progress(word_id, rating):
    db.execute("INSERT OR REPLACE INTO progress VALUES (?, ?)", (word_id, rating))
    db.commit()

def get_progress():
    rows = []
    # your loop goes here
    for row in db.execute("SELECT * FROM progress"):
        rows.append(row)
    return rows
