package lt.zodziai.app.data

import android.content.Context
import lt.zodziai.app.notify.Reminders
import lt.zodziai.app.srs.Scheduler
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The learning engine: levels/lessons, session building, grading, XP, streaks and stats.
 * All state access is serialised on [lock], so it is safe to call from any thread.
 */
class StudyEngine(
    context: Context,
    /** Time source (epoch millis); injectable for tests. */
    internal val clock: () -> Long = System::currentTimeMillis,
    /** Fixed time zone for tests; null = the device's current zone. */
    internal val zoneOverride: ZoneId? = null,
) : StudyApi {

    private val appContext: Context = context.applicationContext
    private val lock = Any()

    private val content = WordRepository.load(appContext)
    override val words: List<Word> = content.words
    override val pronunciationKey: List<PronKey> = content.pronunciationKey
    private val byId: Map<Int, Word> = words.associateBy { it.id }

    private val store = ProgressStore(File(appContext.filesDir, "progress.json")).also { it.load() }

    /** One lesson = up to 5 consecutive words of a level. [index] is its global position. */
    private class LessonDef(val index: Int, val level: Int, val lesson: Int, val words: List<Word>)

    private val lessons: List<LessonDef>
    private val levelNumbers: List<Int>
    /** Global learning sequence (level-major, then order) — the order new words are introduced. */
    private val sequence: List<Word>

    init {
        val byLevel = LinkedHashMap<Int, MutableList<Word>>()
        words.forEach { byLevel.getOrPut(it.day) { mutableListOf() }.add(it) }
        levelNumbers = byLevel.keys.sorted()
        val list = ArrayList<LessonDef>()
        for (lv in levelNumbers) {
            byLevel.getValue(lv).chunked(LESSON_SIZE).forEachIndexed { i, chunk ->
                list += LessonDef(list.size, lv, i + 1, chunk)
            }
        }
        lessons = list
        sequence = list.flatMap { it.words }
    }

    // ================================================================ basic queries

    private val zone: ZoneId get() = zoneOverride ?: ZoneId.systemDefault()
    private fun now() = clock()
    private fun localToday(): LocalDate = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()
    private fun today(): String = localToday().toString()

    override fun wordById(id: Int): Word? = byId[id]

    override fun stateOf(wordId: Int): CardState = synchronized(lock) { state(wordId) }

    override fun masteryOf(wordId: Int): Mastery = synchronized(lock) { Scheduler.mastery(state(wordId)) }

    override fun settings(): Settings = synchronized(lock) { store.settings }

    override fun updateSettings(settings: Settings) {
        val s = ProgressStore.sanitize(settings)
        synchronized(lock) {
            store.settings = s
            store.save()
        }
        Reminders.schedule(appContext, s)
    }

    override fun resetProgress() = synchronized(lock) {
        store.clearProgress()
        store.save()
    }

    private fun state(id: Int): CardState = store.cards[id] ?: CardState(wordId = id)
    private fun introduced(id: Int): Boolean = store.cards[id]?.let { it.introducedAt != 0L && it.phase != CardPhase.NEW } == true
    private fun introducedStates(): List<CardState> =
        store.cards.values.filter { it.introducedAt != 0L && it.phase != CardPhase.NEW && byId.containsKey(it.wordId) }

    // ================================================================ levels & lessons

    private fun isDone(l: LessonDef) = l.words.all { introduced(it.id) }
    private fun isUnlocked(i: Int) =
        i == 0 || isDone(lessons[i - 1]) || lessons[i].words.any { introduced(it.id) }

    private fun statusOf(i: Int): LessonStatus {
        val l = lessons[i]
        val n = l.words.count { introduced(it.id) }
        return when {
            n == l.words.size -> LessonStatus.DONE
            !isUnlocked(i) -> LessonStatus.LOCKED
            n > 0 -> LessonStatus.IN_PROGRESS
            else -> LessonStatus.AVAILABLE
        }
    }

    private fun masteryPercent(ws: List<Word>): Int =
        if (ws.isEmpty()) 0 else ws.sumOf { Scheduler.masteryScore(state(it.id)) } / ws.size

    private fun lessonInfo(i: Int): LessonInfo {
        val l = lessons[i]
        return LessonInfo(l.level, l.lesson, l.words, statusOf(i), masteryPercent(l.words))
    }

    private fun doneLessonIndices(): Set<Int> = lessons.filter { isDone(it) }.map { it.index }.toSet()

    override fun levels(): List<LevelInfo> = synchronized(lock) {
        levelNumbers.map { lv ->
            val infos = lessons.filter { it.level == lv }.map { lessonInfo(it.index) }
            val ws = infos.flatMap { it.words }
            LevelInfo(
                level = lv,
                title = "Level $lv",
                subtitle = ws.take(4).joinToString(", ") { it.lt } + if (ws.size > 4) "…" else "",
                lessons = infos,
                unlocked = infos.firstOrNull()?.status != LessonStatus.LOCKED,
                completed = infos.isNotEmpty() && infos.all { it.status == LessonStatus.DONE },
                masteryPercent = masteryPercent(ws),
            )
        }
    }

    private fun nextLessonIndex(): Int? = lessons.firstOrNull { !isDone(it) }?.index

    // ================================================================ goal, streak, XP

    private fun newRemaining() = sequence.count { !introduced(it.id) }

    private fun goalCriteriaMet(date: String): Boolean {
        val d = store.days[date] ?: return false
        if (d.newWords >= store.settings.dailyNewGoal) return true
        // Nothing left to introduce: finishing the last words, or 10 reviews, counts.
        return newRemaining() == 0 && (d.newWords > 0 || d.reviews >= MIN_REVIEWS_FOR_GOAL)
    }

    /** Marks today's goal as met the first time it is reached; returns bonus XP. */
    private fun checkGoal(): Int {
        val today = today()
        if (store.lastGoalDate == today || !goalCriteriaMet(today)) return 0
        val yesterday = LocalDate.parse(today).minusDays(1).toString()
        store.streak = if (store.lastGoalDate == yesterday) store.streak + 1 else 1
        store.bestStreak = max(store.bestStreak, store.streak)
        store.lastGoalDate = today
        return XP_GOAL_BONUS
    }

    private fun currentStreak(): Int {
        val today = localToday()
        val last = store.lastGoalDate
        return if (last == today.toString() || last == today.minusDays(1).toString()) store.streak else 0
    }

    private fun xpLevelName(xp: Int): String = XP_RANKS.last { xp >= it.first }.second

    // ================================================================ dashboard & stats

    override fun dashboard(): Dashboard = synchronized(lock) {
        val now = now()
        val today = today()
        val intro = introducedStates()
        val mastered = intro.count { Scheduler.mastery(it) == Mastery.MASTERED }
        val day = store.days[today]
        Dashboard(
            dueNow = dueCards(now).let { it.first.size + it.second.size },
            newToday = day?.newWords ?: 0,
            dailyGoal = store.settings.dailyNewGoal,
            goalMetToday = store.lastGoalDate == today,
            streak = currentStreak(),
            bestStreak = store.bestStreak,
            xp = store.xp,
            xpLevelName = xpLevelName(store.xp),
            mastered = mastered,
            learning = intro.size - mastered,
            newRemaining = newRemaining(),
            totalWords = sequence.size,
            strugglingCount = intro.count { it.struggle >= Scheduler.STRUGGLING_THRESHOLD },
            nextLesson = nextLessonIndex()?.let { lessonInfo(it) },
            reviewedToday = day?.reviews ?: 0,
            wordOfTheDay = wordOfTheDay(),
        )
    }

    private fun wordOfTheDay(): Word {
        val pool = sequence.filter { introduced(it.id) }.ifEmpty { return sequence.firstOrNull() ?: words.first() }
        val epochDay = localToday().toEpochDay().toInt()
        return pool[(Scheduler.hash01(epochDay, 0, 3) * pool.size).toInt().coerceIn(0, pool.size - 1)]
    }

    override fun stats(): Stats = synchronized(lock) {
        val now = now()
        val today = localToday()
        val last14 = (13 downTo 0).map { back ->
            val date = today.minusDays(back.toLong()).toString()
            val d = store.days[date]
            DayStat(date, d?.reviews ?: 0, d?.correct ?: 0, d?.newWords ?: 0)
        }

        val byPriority = LinkedHashMap<String, Triple<Int, Int, Int>>()
        val priorities = (listOf("Core", "Useful", "Recognise") + words.map { it.priority }).distinct()
        for (p in priorities) {
            val ws = words.filter { it.priority == p }
            if (ws.isEmpty()) continue
            val ms = ws.map { Scheduler.mastery(state(it.id)) }
            val m = ms.count { it == Mastery.MASTERED }
            val l = ms.count { it == Mastery.LEARNING || it == Mastery.YOUNG }
            byPriority[p] = Triple(m, l, ws.size)
        }

        val totalReviews = store.days.values.sumOf { it.reviews }
        val totalCorrect = store.days.values.sumOf { it.correct }

        val struggling = introducedStates()
            .filter { it.struggle > 0.05 || it.lapses > 0 }
            .sortedWith(hardestFirst)
            .take(20)
            .mapNotNull { s -> byId[s.wordId]?.let { it to s } }

        val forecast = IntArray(7)
        introducedStates().forEach { s ->
            val d = Scheduler.daysUntil(s.dueAt, now, zone).coerceAtLeast(0L)
            if (d < 7) forecast[d.toInt()]++
        }

        Stats(
            last14Days = last14,
            byPriority = byPriority,
            accuracyPercent = if (totalReviews == 0) 0 else (100.0 * totalCorrect / totalReviews).roundToInt(),
            totalReviews = totalReviews,
            strugglingWords = struggling,
            forecast7Days = forecast.toList(),
        )
    }

    private val hardestFirst: Comparator<CardState> =
        compareByDescending<CardState> { it.struggle }
            .thenByDescending { it.lapses }
            .thenByDescending { it.totalAgain }
            .thenBy { it.intervalDays }

    // ================================================================ session building

    /** Due learning cards (with a short learn-ahead window) and due review cards, each prioritised. */
    private fun dueCards(now: Long): Pair<List<CardState>, List<CardState>> {
        val intro = introducedStates()
        val learning = intro
            .filter { (it.phase == CardPhase.LEARNING || it.phase == CardPhase.RELEARNING) && it.dueAt <= now + LEARN_AHEAD }
            .sortedBy { it.dueAt }
        val reviews = intro
            .filter { it.phase == CardPhase.REVIEW && it.dueAt <= now }
            .sortedWith(
                compareByDescending<CardState> { it.struggle }
                    .thenByDescending { (now - it.dueAt).toDouble() / (max(1.0, it.intervalDays) * Scheduler.DAY) }
            )
        return learning to reviews
    }

    private fun nextNewWords(n: Int): List<Word> =
        if (n <= 0) emptyList() else sequence.asSequence().filter { !introduced(it.id) }.take(n).toList()

    override fun startSession(request: SessionRequest): StudySession = synchronized(lock) {
        val now = now()
        val ids: List<Int> = when (request) {
            is SessionRequest.Daily -> buildDaily(now)
            is SessionRequest.DueOnly -> dueCards(now).let { (l, r) -> (l + r).take(DUE_ONLY_CAP).map { it.wordId } }
            is SessionRequest.Tricky -> introducedStates().sortedWith(hardestFirst).take(TRICKY_SIZE).map { it.wordId }
            is SessionRequest.Lesson -> buildLesson(request.level, request.lesson)
        }
        Session(request, ids.distinct())
    }

    private fun buildDaily(now: Long): List<Int> {
        val (learning, reviews) = dueCards(now)
        val due = (learning + reviews).take(DAILY_REVIEW_CAP)
        val learnPart = due.take(min(learning.size, due.size)).map { it.wordId }
        val reviewPart = due.drop(learnPart.size).map { it.wordId }

        val newToday = store.days[today()]?.newWords ?: 0
        var news = nextNewWords(store.settings.dailyNewGoal - newToday).map { it.id }
        if (due.isEmpty() && news.isEmpty()) {
            // Goal met and nothing due: offer the next lesson so the learner is never blocked.
            news = nextLessonIndex()?.let { i -> lessons[i].words.filter { !introduced(it.id) }.map { it.id } }.orEmpty()
        }

        // Interleave: a new card after every 3 reviews, leftovers at the end.
        val mixed = ArrayList<Int>(reviewPart.size + news.size)
        var ni = 0
        reviewPart.forEachIndexed { i, id ->
            mixed += id
            if ((i + 1) % 3 == 0 && ni < news.size) mixed += news[ni++]
        }
        while (ni < news.size) mixed += news[ni++]
        return learnPart + mixed
    }

    private fun buildLesson(level: Int, lesson: Int): List<Int> {
        val l = lessons.firstOrNull { it.level == level && it.lesson == lesson } ?: return emptyList()
        if (!isUnlocked(l.index)) return emptyList()
        val (old, new) = l.words.partition { introduced(it.id) }
        return new.map { it.id } + old.map { state(it.id) }.sortedWith(hardestFirst).map { it.wordId }
    }

    private fun directionFor(s: CardState): Direction =
        if (store.settings.reverseCards && s.phase == CardPhase.REVIEW && Scheduler.useReverse(s.wordId, s.reps))
            Direction.EN_TO_LT else Direction.LT_TO_EN

    // ================================================================ session

    private inner class Session(override val request: SessionRequest, ids: List<Int>) : StudySession {
        private val queue: MutableList<Int> = ids.filter { byId.containsKey(it) }.toMutableList()
        override val initialCount: Int = queue.size

        private val tricky = request is SessionRequest.Tricky
        private val doneLessonsAtStart = doneLessonIndices()
        private val completedLevelsAtStart = completedLevels()

        private val seen = HashSet<Int>()
        private val firstTryCorrect = HashSet<Int>()
        private val completed = HashSet<Int>()
        private val againCounts = LinkedHashMap<Int, Int>()
        private val showCounts = HashMap<Int, Int>()
        private var newLearned = 0
        private var xpGained = 0
        private var summary: SessionSummary? = null

        /** Extra practice on a not-yet-due (or Tricky) review card must not push its due date out. */
        private fun isExtraPractice(s: CardState, r: Rating, now: Long) =
            r != Rating.AGAIN && s.phase == CardPhase.REVIEW && (tricky || s.dueAt > now)

        private fun outcome(s: CardState, r: Rating, now: Long): CardState =
            if (isExtraPractice(s, r, now)) s.copy(
                struggle = Scheduler.updatedStruggle(s.struggle, r),
                totalReviews = s.totalReviews + 1,
                lastReviewedAt = now,
            ) else Scheduler.schedule(s, r, now, zone)

        override fun current(): StudyCard? {
            return synchronized(lock) {
                if (summary != null) return null
                val id = queue.firstOrNull() ?: return null
                val s = state(id)
                val reason = when {
                    s.phase == CardPhase.NEW || s.introducedAt == 0L -> CardReason.NEW
                    tricky -> CardReason.TRICKY
                    s.phase == CardPhase.REVIEW -> CardReason.REVIEW
                    else -> CardReason.LEARNING
                }
                StudyCard(byId.getValue(id), s, directionFor(s), reason)
            }
        }

        override fun previewIntervals(): Map<Rating, String> {
            return synchronized(lock) {
                val id = queue.firstOrNull()
                if (summary != null || id == null) return emptyMap()
                val now = now()
                val s = state(id)
                Rating.values().associateWith { r -> Scheduler.describeDue(outcome(s, r, now), now, zone) }
            }
        }

        override fun answer(rating: Rating): AnswerResult {
            return synchronized(lock) {
                if (summary != null || queue.isEmpty()) return AnswerResult(false, "", 0, false, false)
                val id = queue.removeAt(0)
                val now = now()
                val old = state(id)
                val wasNew = old.phase == CardPhase.NEW || old.introducedAt == 0L
                val next = outcome(old, rating, now)
                store.cards[id] = next

                // Daily stats
                val day = store.day(today())
                day.reviews++
                if (rating != Rating.AGAIN) day.correct++
                if (wasNew) { day.newWords++; newLearned++ }

                // Session bookkeeping
                if (seen.add(id) && rating != Rating.AGAIN) firstTryCorrect += id
                if (rating == Rating.AGAIN) againCounts[id] = (againCounts[id] ?: 0) + 1
                val shows = (showCounts[id] ?: 0) + 1
                showCounts[id] = shows

                // Requeue: AGAIN 3 cards later; a HARD new card once more; in-session learning steps.
                val inLearning = next.phase == CardPhase.LEARNING || next.phase == CardPhase.RELEARNING
                val pos: Int? = when {
                    // Capped like learning steps so a word that is never recalled cannot loop forever;
                    // it stays due in a few minutes and returns in the next session.
                    rating == Rating.AGAIN -> if (shows < MAX_SHOWS_PER_SESSION) 3 else null
                    wasNew && rating == Rating.HARD -> 4
                    inLearning && shows < MAX_SHOWS_PER_SESSION -> if (next.dueAt - now <= 6 * Scheduler.MINUTE) 5 else 8
                    else -> null
                }
                if (pos != null) queue.add(min(pos, queue.size), id)
                else if (rating != Rating.AGAIN) completed += id

                // XP
                var gained = if (wasNew) XP_NEW else when (rating) {
                    Rating.AGAIN -> XP_AGAIN
                    Rating.HARD -> XP_HARD
                    Rating.GOOD -> XP_GOOD
                    Rating.EASY -> XP_EASY
                }
                gained += checkGoal()
                store.xp += gained
                xpGained += gained
                store.save()

                AnswerResult(
                    correct = rating != Rating.AGAIN,
                    nextDueText = "in " + Scheduler.describeDue(next, now, zone),
                    xpGained = gained,
                    requeued = pos != null,
                    newlyMastered = Scheduler.mastery(old) != Mastery.MASTERED && Scheduler.mastery(next) == Mastery.MASTERED,
                )
            }
        }

        override fun remaining(): Int = synchronized(lock) { if (summary != null) 0 else queue.size }

        override fun completedCount(): Int = synchronized(lock) { completed.size }

        override fun isFinished(): Boolean = synchronized(lock) { summary != null || queue.isEmpty() }

        override fun finish(): SessionSummary {
            return synchronized(lock) {
                summary?.let { return it }
                store.save()
                val newlyDone = (doneLessonIndices() - doneLessonsAtStart).maxOrNull()
                val newlyCompletedLevel = (completedLevels() - completedLevelsAtStart).maxOrNull()
                SessionSummary(
                    reviewed = seen.size,
                    correct = firstTryCorrect.size,
                    newLearned = newLearned,
                    xpGained = xpGained,
                    goalMetToday = store.lastGoalDate == today(),
                    streak = currentStreak(),
                    lessonCompleted = newlyDone?.let { lessons[it].level to lessons[it].lesson },
                    levelCompleted = newlyCompletedLevel,
                    hardestWords = againCounts.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] },
                ).also { summary = it }
            }
        }
    }

    private fun completedLevels(): Set<Int> =
        levelNumbers.filter { lv -> lessons.filter { it.level == lv }.all { isDone(it) } }.toSet()

    companion object {
        const val LESSON_SIZE = 5
        const val DAILY_REVIEW_CAP = 60
        const val DUE_ONLY_CAP = 150
        const val TRICKY_SIZE = 15
        const val MIN_REVIEWS_FOR_GOAL = 10
        const val MAX_SHOWS_PER_SESSION = 6
        const val LEARN_AHEAD = 20 * Scheduler.MINUTE

        const val XP_NEW = 10
        const val XP_GOOD = 5
        const val XP_EASY = 6
        const val XP_HARD = 3
        const val XP_AGAIN = 1
        const val XP_GOAL_BONUS = 20

        val XP_RANKS = listOf(
            0 to "Naujokas (Beginner)",
            200 to "Mokinys (Student)",
            600 to "Keliautojas (Traveller)",
            1500 to "Kalbėtojas (Speaker)",
            3000 to "Vilnietis (Local)",
            6000 to "Meistras (Master)",
        )
    }
}
