# Žodžiai — Lithuanian flashcards

A free Android flashcard app for learning the 491 most common spoken Lithuanian words, built for Hindi, Punjabi and English speakers.

## Features
- **Spaced repetition + active recall.** Rate each card Again / Hard / Good / Easy. Words you struggle with come back sooner; words you know drift out to weeks and months.
- **Levels and lessons.** 20 levels, each split into 5-word lessons that unlock in order (Core words first, then Useful, then Recognise, by frequency).
- **Daily goal** of at least 5 new words, with streaks, XP and ranks.
- **Hints** hidden until you tap: pronunciation, an example phrase, then the memory anchor.
- **Answer tabs** you can swipe between: Meaning (English, Hindi, Punjabi), Say it (Devanagari pronunciation guide + text-to-speech), Anchor (memory hooks and Sanskrit word links), Use it, and Vilnius tips.
- Daily reminders, stats and a "Tricky words" practice mode.

## Build
Requires JDK 17 and the Android SDK (compileSdk 36).

```bash
./gradlew assembleRelease
```

Run the tests with `./gradlew :app:testDebugUnitTest`.

## Project layout
- `app/src/main/assets/words.json` — the word list
- `app/src/main/java/lt/zodziai/app/data`, `srs` — learning engine and scheduler
- `app/src/main/java/lt/zodziai/app/ui` — Jetpack Compose screens
- `app/src/main/java/lt/zodziai/app/notify` — daily reminders

## Credits
Word frequency ranking from [hermitdave/FrequencyWords](https://github.com/hermitdave/FrequencyWords) (OpenSubtitles 2018).

## Support
If the app helps you, you can [buy me a coffee](https://www.buymeacoffee.com/jitesh.sharma) ☕

## License
[MIT](LICENSE) © 2026 Jitesh Sharma
