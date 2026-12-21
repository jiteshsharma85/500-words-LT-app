package lt.zodziai.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import lt.zodziai.app.ZodziaiApp
import lt.zodziai.app.data.CardState
import lt.zodziai.app.data.Dashboard
import lt.zodziai.app.data.LessonInfo
import lt.zodziai.app.data.LevelInfo
import lt.zodziai.app.data.Mastery
import lt.zodziai.app.data.PronKey
import lt.zodziai.app.data.Rating
import lt.zodziai.app.data.SessionRequest
import lt.zodziai.app.data.SessionSummary
import lt.zodziai.app.data.Settings
import lt.zodziai.app.data.Stats
import lt.zodziai.app.data.StudyApi
import lt.zodziai.app.data.StudyCard
import lt.zodziai.app.data.StudySession
import lt.zodziai.app.data.Word

/** One-shot feedback after rating a card (drives the floating "+XP" and the "Mastered!" snackbar). */
data class Feedback(
    val id: Int,
    val xp: Int,
    val correct: Boolean,
    val nextDue: String,
    val mastered: Boolean,
    val word: String,
)

data class SessionUiState(
    val request: SessionRequest,
    val initialCount: Int,
    val card: StudyCard?,
    /** Increments every time the current card changes (used as animation key). */
    val cardKey: Int,
    val flipped: Boolean,
    val hintsShown: Int,
    val previews: Map<Rating, String>,
    val completed: Int,
    val remaining: Int,
    val feedback: Feedback?,
    val finished: Boolean,
) {
    val isEmpty: Boolean get() = initialCount == 0 || (card == null && !finished)
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val study: StudyApi = (app as ZodziaiApp).study

    val speaker = Speaker(app)

    val pronunciationKey: List<PronKey> get() = study.pronunciationKey
    val totalWords: Int get() = study.words.size

    var dashboard by mutableStateOf(study.dashboard())
        private set
    var levels by mutableStateOf(study.levels())
        private set
    var stats by mutableStateOf(study.stats())
        private set
    var settings by mutableStateOf(study.settings())
        private set

    var session by mutableStateOf<SessionUiState?>(null)
        private set
    var summary by mutableStateOf<SessionSummary?>(null)
        private set

    /** The "Lithuanian voice not installed" snackbar is shown only once per app run. */
    var ttsWarningShown = false

    /** Id of the last feedback whose floating XP animation already played (avoids replay on rotation). */
    var lastFeedbackAnimated = 0

    private var active: StudySession? = null
    private var keyCounter = 0
    private var feedbackCounter = 0

    fun refresh() {
        dashboard = study.dashboard()
        levels = study.levels()
        stats = study.stats()
        settings = study.settings()
    }

    fun masteryOf(wordId: Int): Mastery = study.masteryOf(wordId)
    fun stateOf(wordId: Int): CardState = study.stateOf(wordId)
    fun wordById(id: Int): Word? = study.wordById(id)

    fun findLesson(level: Int, lesson: Int): LessonInfo? =
        levels.firstOrNull { it.level == level }?.lessons?.firstOrNull { it.lesson == lesson }

    fun findLevel(level: Int): LevelInfo? = levels.firstOrNull { it.level == level }

    // ---------------- Study session ----------------

    fun startSession(request: SessionRequest) {
        active?.let { if (!it.isFinished()) it.finish() }
        summary = null
        val s = study.startSession(request)
        active = s
        keyCounter++
        session = snapshot(s, flipped = false, hints = 0, feedback = null)
    }

    private fun snapshot(s: StudySession, flipped: Boolean, hints: Int, feedback: Feedback?): SessionUiState {
        val card = if (s.isFinished()) null else s.current()
        return SessionUiState(
            request = s.request,
            initialCount = s.initialCount,
            card = card,
            cardKey = keyCounter,
            flipped = flipped,
            hintsShown = hints,
            previews = if (card != null) s.previewIntervals() else emptyMap(),
            completed = s.completedCount(),
            remaining = s.remaining(),
            feedback = feedback,
            finished = s.initialCount > 0 && card == null,
        )
    }

    fun flip() {
        session = session?.copy(flipped = true)
    }

    fun revealHint() {
        val s = session ?: return
        if (s.hintsShown < MAX_HINTS) session = s.copy(hintsShown = s.hintsShown + 1)
    }

    fun answer(rating: Rating) {
        val s = active ?: return
        if (s.isFinished()) return
        // Ratings are only valid on a revealed card. The rating row stays tappable while it fades
        // out, so a fast double-tap would otherwise grade the next (unseen) card too.
        if (session?.flipped != true) return
        val card = s.current() ?: return
        val result = s.answer(rating)
        feedbackCounter++
        keyCounter++
        val fb = Feedback(
            id = feedbackCounter,
            xp = result.xpGained,
            correct = result.correct,
            nextDue = result.nextDueText,
            mastered = result.newlyMastered,
            word = card.word.lt,
        )
        if (s.isFinished()) {
            summary = s.finish()
            refresh()
        }
        session = snapshot(s, flipped = false, hints = 0, feedback = fb)
    }

    /**
     * Quit early. Persists progress. Returns true if anything was studied (so a summary is worth showing).
     */
    fun quitSession(): Boolean {
        val s = active ?: run { session = null; return false }
        val result = s.finish()
        active = null
        session = null
        refresh()
        return if (result.reviewed > 0) {
            summary = result
            true
        } else {
            summary = null
            false
        }
    }

    fun clearSession() {
        active?.let { if (!it.isFinished()) it.finish() }
        active = null
        session = null
    }

    fun clearSummary() {
        summary = null
        if (active?.isFinished() == true) {
            active = null
            session = null
        }
    }

    // ---------------- Settings ----------------

    fun updateSettings(newSettings: Settings) {
        study.updateSettings(newSettings)
        settings = study.settings()
        dashboard = study.dashboard()
    }

    fun resetProgress() {
        clearSession()
        summary = null
        study.resetProgress()
        refresh()
    }

    override fun onCleared() {
        speaker.shutdown()
        super.onCleared()
    }

    companion object {
        const val MAX_HINTS = 3
    }
}
