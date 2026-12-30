import json
import secrets
from database import get_progress, save_progress, save_user, get_user, save_token
from passwords import hasher
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

with open("words.json", encoding="utf-8") as file:
    data = json.load(file)

words = data["words"]

app = FastAPI()


@app.get("/first")
def first_word():
    return words[0]

@app.get("/words/{word_id}")
def get_word(word_id: int):
    # your loop goes here
    for i in range(len(words)):
        if words[i]["id"] == word_id:
            return words[i]
    raise HTTPException(status_code=404, detail="Word not found")

@app.get("/words")
def all_word():
    list_lt = []
    for i in range(len(words)):
        list_lt.append(words[i]["lt"])
    return list_lt

@app.get("/progress")
def show_progress():
    return get_progress()

@app.post("/progress")
def add_progress(word_id: int, rating: str):
    get_word(word_id)
    if rating not in ["again", "hard", "good", "easy"]:
        raise HTTPException(status_code=400, detail="Invalid rating")
    save_progress(word_id, rating)
    return "saved"

class NewUser(BaseModel):
    username: str
    password: str

@app.post("/signup")
def signup(user: NewUser):
    if get_user(user.username) is not None:
        raise HTTPException(status_code=400, detail="User name is already taken")
    if len(user.password) < 8:
        raise HTTPException(status_code=400, detail="Password should be at least 8 characters long")
    scrambled = hasher.hash(user.password)
    save_user(user.username, scrambled)
    return "user created"

@app.post("/login")
def login(user: NewUser):
    row = get_user(user.username)
    if row is None or not hasher.verify(user.password, row[2]):
        raise HTTPException(status_code=401, detail="Wrong username or password")
    token = secrets.token_hex(32)
    save_token(token, row[0])
    return token