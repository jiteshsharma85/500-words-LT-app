import json
from fastapi import FastAPI, HTTPException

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