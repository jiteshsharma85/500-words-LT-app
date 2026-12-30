package lt.zodziai.app.data

/*
 * SHARED CONTRACT between the learning engine (data/, srs/, notify/) and the UI (ui/).
 * Do not change signatures without updating both sides.
 *
 * Content structure (from the user's Excel sheet, assets/words.json):
 *  - 500 words, already sorted by `order`
 *    = sheet Day, then priority (Core > Useful > Recognise), then frequency rank.
 *  - LEVEL  = sheet "Day" (1..20, ~25 words each).
 *  - LESSON = a subsection of a level: 5 consecutive words (the daily goal unit).
 *    Lessons are numbered 1..n inside each level; the last may hold fewer than 5.
 *  - Levels/lessons unlock strictly in order: lesson k+1 unlocks when lesson k has
 *    been introduced (all its words studied at least once). Level N+1 unlocks when
 *    every lesson of level N has been introduced.
 */

data class Word(
    val id: Int,            // unique, 1..500; equals the frequency rank except for the 9 replacement words
    val lt: String,         // Lithuanian word
    val en: String,         // English meaning
    val exampleEn: String,  // English example sentence
    val hi: String,         // Hindi meaning (Devanagari)
    val pa: String,         // Punjabi meaning (Gurmukhi + romanisation)
    val say: String,        // pronunciation "Devanagari | STRESS-latin" (CAPS = stressed)
    val anchor: String,     // memory anchor (mnemonic)
    val root: String,       // Sanskrit / root link; may be empty
    val phraseLt: String,   // Lithuanian phrase
    val phraseEn: String,   // its English translation; may be empty
    val grammar: String,    // grammar / base form
    val type: String,       // noun, verb, pronoun ...
    val priority: String,   // "Core" | "Useful" | "Recognise"
    val day: Int,           // sheet Day = level number
    val rank: Int,          // frequency rank
    val tip: String,        // Vilnius tip
    val order: Int,         // global learning order (0-based)
)

data class PronKey(val letter: String, val devanagari: String, val sounds: String)

enum class Rating { AGAIN, HARD, GOOD, EASY }

enum class CardPhase { NEW, LEARNING, REVIEW, RELEARNING }

/** Persistent spaced-repetition state of one word. */
data class CardState(
    val wordId: Int,
    val phase: CardPhase = CardPhase.NEW,
    val dueAt: Long = 0L,            // epoch millis when next due
    val intervalDays: Double = 0.0,
    val ease: Double = 2.5,
    val reps: Int = 0,               // successful reviews in a row (REVIEW phase)
    val lapses: Int = 0,             // times forgotten after being learned
    val step: Int = 0,               // index into learning steps
    val totalReviews: Int = 0,
    val totalAgain: Int = 0,
    val lastReviewedAt: Long = 0L,
    val introducedAt: Long = 0L,     // 0 = never studied
    val struggle: Double = 0.0,      // 0..1, smoothed "how hard is this word for me"
)

/** A word is "known" once REVIEW phase with interval >= 21 days ("mastered"), "learning" otherwise. */
enum class Mastery { NEW, LEARNING, YOUNG, MASTERED }

enum class Direction { LT_TO_EN, EN_TO_LT }

enum class CardReason { NEW, LEARNING, REVIEW, TRICKY }

data class StudyCard(
    val word: Word,
    val state: CardState,
    val direction: Direction,
    val reason: CardReason,
)

sealed class SessionRequest {
    /** Smart daily session: due reviews (struggling first, interleaved) + up to dailyNewGoal new words in order. */
    data object Daily : SessionRequest()
    /** Study one specific lesson (introduce its new words, or re-practise it if already done). */
    data class Lesson(val level: Int, val lesson: Int) : SessionRequest()
    /** Extra practice on the words I struggle with most (highest struggle / lapses), up to 15 cards. */
    data object Tricky : SessionRequest()
    /** Review everything currently due, no new words. */
    data object DueOnly : SessionRequest()
}

data class AnswerResult(
    val correct: Boolean,            // rating != AGAIN
    val nextDueText: String,         // e.g. "in 10 min", "in 3 days"
    val xpGained: Int,
    val requeued: Boolean,           // card will come back later in this session
    val newlyMastered: Boolean,
)

data class SessionSummary(
    val reviewed: Int,
    val correct: Int,
    val newLearned: Int,
    val xpGained: Int,
    val goalMetToday: Boolean,
    val streak: Int,
    val lessonCompleted: Pair<Int, Int>?,   // (level, lesson) just finished, if any
    val levelCompleted: Int?,               // level just finished, if any
    val hardestWords: List<Word>,           // words answered AGAIN this session
)

interface StudySession {
    val request: SessionRequest
    /** Number of distinct cards in the session at start. */
    val initialCount: Int
    /** Current card, or null when the session is finished. */
    fun current(): StudyCard?
    /** Human-readable interval preview for each rating of the current card, e.g. AGAIN -> "1 min". */
    fun previewIntervals(): Map<Rating, String>
    /** Grade the current card and advance. AGAIN re-queues the card a few positions later (active recall until right). */
    fun answer(rating: Rating): AnswerResult
    /** Cards still to show (including requeued ones). */
    fun remaining(): Int
    /** Distinct cards finished (answered correctly at least once with no pending requeue). */
    fun completedCount(): Int
    fun isFinished(): Boolean
    /** Call when finished (or when the user quits early) to persist and get results. Safe to call twice. */
    fun finish(): SessionSummary
}

enum class LessonStatus { LOCKED, AVAILABLE, IN_PROGRESS, DONE }

data class LessonInfo(
    val level: Int,
    val lesson: Int,                // 1-based inside the level
    val words: List<Word>,
    val status: LessonStatus,
    val masteryPercent: Int,        // 0..100 average mastery of its words
)

data class LevelInfo(
    val level: Int,
    val title: String,              // e.g. "Level 1"
    val subtitle: String,           // e.g. "I, you, and, is — the very basics"
    val lessons: List<LessonInfo>,
    val unlocked: Boolean,
    val completed: Boolean,         // all lessons introduced
    val masteryPercent: Int,
)

data class Dashboard(
    val dueNow: Int,                // reviews due right now
    val newToday: Int,              // new words introduced today
    val dailyGoal: Int,             // settings.dailyNewGoal
    val goalMetToday: Boolean,
    val streak: Int,                // consecutive days goal met (today counts once met)
    val bestStreak: Int,
    val xp: Int,
    val xpLevelName: String,        // fun rank title e.g. "Naujokas (Beginner)"
    val mastered: Int,
    val learning: Int,
    val newRemaining: Int,
    val totalWords: Int,
    val strugglingCount: Int,
    val nextLesson: LessonInfo?,    // next lesson to introduce
    val reviewedToday: Int,
    val wordOfTheDay: Word,
)

data class DayStat(val date: String /* yyyy-MM-dd */, val reviews: Int, val correct: Int, val newWords: Int)

data class Stats(
    val last14Days: List<DayStat>,           // oldest first, always 14 entries
    val byPriority: Map<String, Triple<Int, Int, Int>>, // priority -> (mastered, learning, total)
    val accuracyPercent: Int,
    val totalReviews: Int,
    val strugglingWords: List<Pair<Word, CardState>>, // top 20, hardest first
    val forecast7Days: List<Int>,            // reviews due on each of the next 7 days (index 0 = today)
)

data class Settings(
    val dailyNewGoal: Int = 5,       // min 5 (user's requested minimum), max 25
    val remindersOn: Boolean = true,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val reverseCards: Boolean = true, // also quiz English -> Lithuanian once a word is past learning
    val autoPlayAudio: Boolean = false,
)

interface StudyApi {
    val words: List<Word>                   // sorted by order
    val pronunciationKey: List<PronKey>
    fun wordById(id: Int): Word?
    fun stateOf(wordId: Int): CardState
    fun masteryOf(wordId: Int): Mastery
    fun levels(): List<LevelInfo>
    fun dashboard(): Dashboard
    fun stats(): Stats
    fun startSession(request: SessionRequest): StudySession
    fun settings(): Settings
    fun updateSettings(settings: Settings)
    fun resetProgress()
}
