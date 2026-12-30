import json

with open("words.json", encoding="utf-8") as file:
    data = json.load(file)

words = data["words"]
print(len(words))
print(words[0]["lt"], "=", words[0]["en"])

print(type(data))
print(type(words))
print(type(words[0]))