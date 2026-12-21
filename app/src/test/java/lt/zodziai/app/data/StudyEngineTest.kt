package lt.zodziai.app.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import lt.zodziai.app.srs.Scheduler
import lt.zodziai.app.ui.components.relevantPronKeys
import lt.zodziai.app.ui.components.splitSay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

/**
 * Exercises the real StudyEngine (real words.json from assets, real progress file) with a
 * controllable clock, simulating a learner over ~30 days.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35]) // SDK 36 sandbox needs Java 21; build uses 17
class StudyEngineTest {

    private lateinit var ctx: Context
    private var t = 0L
    private val day = Scheduler.DAY
    private var start = 0L

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        File(ctx.filesDir, "progress.json").delete()
        // Today (real date, so ProgressStore's 400-day pruning never interferes) at 09:00 UTC.
        val today = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneOffset.UTC).toLocalDate()
        start = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 9 * Scheduler.HOUR
        t = start
    }

    private fun engine() = StudyEngine(ctx, clock = { t }, zoneOverride = ZoneOffset.UTC)

    private class Run(val initialCount: Int, val answers: Int, val distinct: Set<Int>, val summary: SessionSummary)

    /** Plays a whole session; [rate] gets the card and how often it was already shown this session. */
    private fun play(session: StudySession, maxAnswers: Int = 2000, rate: (StudyCard, Int) -> Rating): Run {
        val shown = HashMap<Int, Int>()
        var answers = 0
        while (!session.isFinished()) {
            val card = session.current()
            assertNotNull("unfinished session must have a current card", card)
            card!!
            assertEquals(4, session.previewIntervals().size)
            val n = shown[card.word.id] ?: 0
            shown[card.word.id] = n + 1
            session.answer(rate(card, n))
            answers++
            t += 8_000L
            assertTrue("session did not terminate (requeue loop?)", answers <= maxAnswers)
        }
        assertNull(session.current())
        assertEquals(0, session.remaining())
        val summary = session.finish()
        assertEquals("finish() must be idempotent", summary, session.finish())
        return Run(session.initialCount, answers, shown.keys, summary)
    }

    // ------------------------------------------------------------------ structure

    @Test
    fun levelsReportTwentyLevelsWithCorrectLessons() {
        val e = engine()
        assertEquals(491, e.words.size)
        val levels = e.levels()
        assertEquals(20, levels.size)
        assertEquals((1..20).toList(), levels.map { it.level })
        val byDay = e.words.groupBy { it.day }
        for (lv in levels) {
            val n = byDay.getValue(lv.level).size
            assertEquals("lesson count of level ${lv.level}", (n + 4) / 5, lv.lessons.size)
            assertEquals((1..lv.lessons.size).toList(), lv.lessons.map { it.lesson })
            assertTrue(lv.lessons.dropLast(1).all { it.words.size == 5 })
            assertTrue(lv.lessons.last().words.size in 1..5)
            // Words keep the sheet order inside the level.
            val ids = lv.lessons.flatMap { it.words }.map { it.order }
            assertEquals(ids.sorted(), ids)
        }
        assertEquals(491, levels.sumOf { l -> l.lessons.sumOf { it.words.size } })
        // Fresh: only Level 1 Lesson 1 is open.
        assertTrue(levels[0].unlocked)
        assertTrue(levels.drop(1).none { it.unlocked })
        assertEquals(LessonStatus.AVAILABLE, levels[0].lessons[0].status)
        assertTrue(levels[0].lessons.drop(1).all { it.status == LessonStatus.LOCKED })
    }

    // ------------------------------------------------------------------ 30-day learner

    @Test
    fun thirtyDayLearnerSimulation() {
        val e = engine()
        val seq = e.levels().flatMap { l -> l.lessons.flatMap { it.words } }
        // Three kinds of words, by their position in the learning sequence:
        val stuck = setOf(seq[6].id, seq[13].id)                                         // never recalled
        val struggling = seq.indices.filter { it % 5 == 2 }.map { seq[it].id }.toSet() - stuck // fail first try each session
        val easy = seq.indices.filter { it % 5 == 4 }.map { seq[it].id }.toSet()             // always EASY

        fun rate(c: StudyCard, n: Int): Rating = when (c.word.id) {
            in stuck -> Rating.AGAIN
            in struggling -> if (n == 0) Rating.AGAIN else Rating.GOOD
            in easy -> Rating.EASY
            else -> Rating.GOOD
        }

        var lastXp = 0
        val introducedOrder = ArrayList<Int>()
        for (d in 0 until 30) {
            t = start + d * day
            val session = e.startSession(SessionRequest.Daily)
            val newBefore = e.words.filter { e.stateOf(it.id).introducedAt == 0L }.map { it.id }.toSet()

            if (d == 0) {
                assertEquals(5, session.initialCount)
                val first = session.current()!!
                assertEquals("ir", first.word.lt)
                assertEquals(CardReason.NEW, first.reason)
            }

            val run = play(session) { c, n -> rate(c, n) }
            assertEquals("no card lost: every card shown", run.initialCount, run.distinct.size)

            val newlyIntroduced = run.distinct.filter { it in newBefore }
            assertEquals("day ${d + 1}: 5 new words", 5, newlyIntroduced.size)
            introducedOrder += newlyIntroduced.sortedBy { id -> seq.indexOfFirst { it.id == id } }
            assertEquals(5, run.summary.newLearned)
            assertTrue(run.summary.goalMetToday)
            assertEquals(d + 1, run.summary.streak)

            if (d == 0) {
                val lesson1 = e.levels()[0].lessons[0]
                assertEquals(seq.take(5).map { it.id }.toSet(), run.distinct)
                assertEquals(lesson1.words.map { it.id }.toSet(), run.distinct)
                assertEquals(listOf("ir", "aš", "tai", "kad", "tu"), lesson1.words.map { it.lt })
                assertEquals(LessonStatus.DONE, lesson1.status)
                assertEquals(1 to 1, run.summary.lessonCompleted)
            }

            // Lessons unlock strictly in order: DONE* then at most one open lesson, then LOCKED*.
            val statuses = e.levels().flatMap { l -> l.lessons.map { it.status } }
            val firstNotDone = statuses.indexOfFirst { it != LessonStatus.DONE }
            assertTrue(statuses.take(firstNotDone).all { it == LessonStatus.DONE })
            assertTrue(statuses[firstNotDone] == LessonStatus.AVAILABLE || statuses[firstNotDone] == LessonStatus.IN_PROGRESS)
            assertTrue(statuses.drop(firstNotDone + 1).all { it == LessonStatus.LOCKED })
            assertEquals((d + 1), firstNotDone) // one lesson per day

            val dash = e.dashboard()
            assertTrue(dash.goalMetToday)
            assertEquals(d + 1, dash.streak)
            assertTrue("XP must grow", dash.xp > lastXp)
            lastXp = dash.xp
            assertEquals(5, dash.newToday)
        }

        // New words were introduced exactly in sheet order.
        assertEquals(seq.take(150).map { it.id }, introducedOrder)
        assertEquals(30, e.levels().flatMap { it.lessons }.count { it.status == LessonStatus.DONE })
        assertEquals(6, e.levels().count { it.completed })

        // Compare words introduced in the first 15 days.
        val early = seq.take(75).map { it.id }.toSet()
        val easyStates = (easy intersect early).map { e.stateOf(it) }
        val strugStates = (struggling intersect early).map { e.stateOf(it) }
        val easyAvg = easyStates.map { it.intervalDays }.average()
        val strugAvg = strugStates.map { it.intervalDays }.average()
        println("easy avg interval=$easyAvg  struggling avg interval=$strugAvg")
        assertTrue("struggling words must come back sooner ($strugAvg vs $easyAvg)", strugAvg * 3 < easyAvg)
        assertTrue(strugStates.all { it.struggle > easyStates.maxOf { s -> s.struggle } })
        assertTrue(strugStates.all { it.dueAt <= t + 8 * day })

        // Easy words reach long intervals.
        val first5Easy = e.stateOf(seq[4].id)
        assertTrue("easy word interval ${first5Easy.intervalDays}", first5Easy.intervalDays >= 21.0)
        assertEquals(Mastery.MASTERED, e.masteryOf(seq[4].id))
        assertTrue(e.dashboard().mastered > 0)

        // Stuck words never graduate and stay in short learning loops.
        stuck.forEach { assertEquals(Mastery.LEARNING, e.masteryOf(it)) }

        // Tricky surfaces the struggling and stuck words.
        val tricky = e.startSession(SessionRequest.Tricky)
        assertEquals(StudyEngine.TRICKY_SIZE, tricky.initialCount)
        val trickyIds = HashSet<Int>()
        val run = play(tricky) { c, _ -> trickyIds += c.word.id; Rating.GOOD }
        assertTrue("stuck words in Tricky", trickyIds.containsAll(stuck))
        assertTrue("Tricky = hard words", trickyIds.all { it in struggling || it in stuck })
        assertEquals(StudyEngine.TRICKY_SIZE, run.distinct.size)
        val stats = e.stats()
        assertTrue(stats.strugglingWords.take(5).all { (w, _) -> w.id in struggling || w.id in stuck })
        assertEquals(14, stats.last14Days.size)
        assertEquals(7, stats.forecast7Days.size)
        assertTrue(e.dashboard().strugglingCount >= stuck.size)

        // Persistence across a new engine instance.
        val e2 = engine()
        for (w in e.words) assertEquals(e.stateOf(w.id), e2.stateOf(w.id))
        assertEquals(e.dashboard(), e2.dashboard())
        assertEquals(e.levels(), e2.levels())

        // Skipping two days breaks the streak; best streak remains.
        t = start + 32 * day
        val dash = e2.dashboard()
        assertEquals(0, dash.streak)
        assertEquals(30, dash.bestStreak)
        assertTrue(dash.dueNow > 0)
    }

    // ------------------------------------------------------------------ session behaviour

    @Test
    fun alwaysAgainSessionTerminates() {
        val e = engine()
        val run = play(e.startSession(SessionRequest.Daily), maxAnswers = 5 * StudyEngine.MAX_SHOWS_PER_SESSION) { _, _ -> Rating.AGAIN }
        assertEquals(5, run.distinct.size)
        assertEquals(5, run.summary.hardestWords.size)
        assertEquals(0, run.summary.correct)
        // The failed words are due again soon (next session), not lost.
        t += 30 * Scheduler.MINUTE
        val again = e.startSession(SessionRequest.Daily)
        assertTrue(again.initialCount >= 5)
    }

    @Test
    fun lessonRequestsRespectUnlocking() {
        val e = engine()
        assertEquals(0, e.startSession(SessionRequest.Lesson(1, 2)).initialCount) // locked
        assertEquals(0, e.startSession(SessionRequest.Lesson(99, 1)).initialCount) // nonexistent
        play(e.startSession(SessionRequest.Lesson(1, 1))) { _, _ -> Rating.GOOD }
        assertEquals(LessonStatus.DONE, e.levels()[0].lessons[0].status)
        assertEquals(LessonStatus.AVAILABLE, e.levels()[0].lessons[1].status)
        assertEquals(0, e.startSession(SessionRequest.Lesson(1, 3)).initialCount)
        // Re-practising a done lesson works and does not reintroduce words.
        val again = play(e.startSession(SessionRequest.Lesson(1, 1))) { _, _ -> Rating.GOOD }
        assertEquals(5, again.distinct.size)
        assertEquals(0, again.summary.newLearned)
        // Goal met + nothing due: Daily still offers the next lesson instead of an empty screen.
        val daily = e.startSession(SessionRequest.Daily)
        assertEquals(e.levels()[0].lessons[1].words.map { it.id }.toSet(),
            play(daily) { _, _ -> Rating.GOOD }.distinct)
    }

    @Test
    fun emptySessionsAreHandled() {
        val e = engine()
        for (req in listOf(SessionRequest.DueOnly, SessionRequest.Tricky, SessionRequest.Lesson(3, 1))) {
            val s = e.startSession(req)
            assertEquals(0, s.initialCount)
            assertTrue(s.isFinished())
            assertNull(s.current())
            assertTrue(s.previewIntervals().isEmpty())
            assertFalse(s.answer(Rating.GOOD).correct)
            assertEquals(0, s.remaining())
            val sum = s.finish()
            assertEquals(0, sum.reviewed)
            assertEquals(sum, s.finish())
        }
        assertEquals(0, e.dashboard().xp)
    }

    @Test
    fun quittingEarlyKeepsProgress() {
        val e = engine()
        val s = e.startSession(SessionRequest.Daily)
        s.answer(Rating.GOOD)
        s.answer(Rating.GOOD)
        val sum = s.finish()
        assertEquals(2, sum.newLearned)
        assertTrue(s.isFinished())
        assertNull(s.current())
        // Answering after finish is ignored.
        assertEquals(0, s.answer(Rating.GOOD).xpGained)
        // Next Daily tops up to the goal: 3 more new words (plus the 2 learning ones).
        val next = e.startSession(SessionRequest.Daily)
        val run = play(next) { _, _ -> Rating.GOOD }
        assertEquals(3, run.summary.newLearned)
        assertEquals(5, run.distinct.size)
        assertTrue(e.dashboard().goalMetToday)
    }

    @Test
    fun dailyGoalClampedAndHonoured() {
        val e = engine()
        e.updateSettings(e.settings().copy(dailyNewGoal = 1))
        assertEquals(5, e.settings().dailyNewGoal)
        e.updateSettings(e.settings().copy(dailyNewGoal = 100))
        assertEquals(25, e.settings().dailyNewGoal)
        e.updateSettings(e.settings().copy(dailyNewGoal = 10, reminderHour = 30))
        assertEquals(10, e.settings().dailyNewGoal)
        assertEquals(23, e.settings().reminderHour)
        val run = play(e.startSession(SessionRequest.Daily)) { _, _ -> Rating.GOOD }
        assertEquals(10, run.summary.newLearned)
        assertEquals(10, engine().settings().dailyNewGoal) // persisted
    }

    @Test
    fun corruptProgressFileDoesNotCrash() {
        File(ctx.filesDir, "progress.json").writeText("{ this is not json \u0000")
        val e = engine()
        assertEquals(0, e.dashboard().xp)
        assertEquals(20, e.levels().size)
        assertEquals(5, e.startSession(SessionRequest.Daily).initialCount)
        assertTrue(File(ctx.filesDir, "progress.json.corrupt").exists())

        // Partially bad data: one broken card, wrong types, bad dates.
        File(ctx.filesDir, "progress.json").writeText(
            """{"xp":"lots","streak":-4,"lastGoal":"yesterday","settings":{"dailyNewGoal":0},
               "cards":[{"id":1,"p":"REVIEW","due":0,"ivl":"NaN","ease":99,"intro":5},{"p":"X"},7],
               "days":{"not-a-date":[1,2,3],"2025-01-01":[3,2,1]}}"""
        )
        val e2 = engine()
        assertEquals(5, e2.settings().dailyNewGoal)
        assertEquals(CardPhase.REVIEW, e2.stateOf(1).phase)
        assertEquals(5.0, e2.stateOf(1).ease, 0.0)
        e2.dashboard(); e2.stats(); e2.levels()
        play(e2.startSession(SessionRequest.Daily)) { _, _ -> Rating.GOOD }
    }

    @Test
    fun resetProgressClearsEverything() {
        val e = engine()
        play(e.startSession(SessionRequest.Daily)) { _, _ -> Rating.GOOD }
        assertTrue(e.dashboard().xp > 0)
        e.resetProgress()
        assertEquals(0, e.dashboard().xp)
        assertEquals(0, engine().dashboard().xp)
        assertEquals(LessonStatus.AVAILABLE, e.levels()[0].lessons[0].status)
    }

    // ------------------------------------------------------------------ pronunciation helpers (UI, pure)

    @Test
    fun pronunciationKeyFilteringOnRealWords() {
        val e = engine()
        val keys = e.pronunciationKey
        fun letters(lt: String) = relevantPronKeys(lt, keys).map { it.letter }
        assertEquals(listOf("š", "a, ą"), letters("aš"))
        assertEquals(listOf("č", "i", "ū, ų", "a, ą"), letters("ačiū"))
        assertTrue("No aspiration" in letters("kad"))
        assertFalse("No aspiration" in letters("aš"))
        val ch = letters("chemija")
        assertTrue("ch" in ch); assertFalse("h" in ch); assertFalse("c" in ch)
        assertEquals("आश" to "AHSH", splitSay(e.words.first { it.lt == "aš" }.say))
        // Every word has a "Devanagari | LATIN" pronunciation.
        assertTrue(e.words.all { splitSay(it.say).second.isNotEmpty() })
    }
}
