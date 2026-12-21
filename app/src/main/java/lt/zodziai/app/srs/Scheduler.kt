package lt.zodziai.app.srs

import lt.zodziai.app.data.CardPhase
import lt.zodziai.app.data.CardState
import lt.zodziai.app.data.Mastery
import lt.zodziai.app.data.Rating
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Pure-Kotlin SM-2 / Anki-style scheduler (no Android imports, unit-testable).
 *
 * - Learning steps 1 min -> 10 min, then graduate to 1 day (EASY: 4 days).
 * - Lapse: relearn step 10 min, ease -0.2 (min 1.3), new interval = old * 0.2 clamped to 1..14 days.
 * - Review: HARD ivl*1.2 (ease -0.15), GOOD ivl*ease, EASY ivl*ease*1.3 (ease +0.15),
 *   with Anki-style credit for lateness, ±5 % deterministic fuzz above 2 days, cap 365 days.
 * - "Struggle" (EMA of failures) shortens review intervals by up to 40 %, so words the
 *   learner finds hard come back more often while easy words drift to long intervals.
 * - Review due dates snap to the start of the local day, so "due in 1 day" means "due tomorrow".
 */
object Scheduler {
    const val MINUTE = 60_000L
    const val HOUR = 60 * MINUTE
    const val DAY = 24 * HOUR

    val LEARNING_STEPS = longArrayOf(1 * MINUTE, 10 * MINUTE)
    val RELEARNING_STEPS = longArrayOf(10 * MINUTE)

    const val GRADUATING_DAYS = 1.0
    const val EASY_DAYS = 4.0
    const val START_EASE = 2.5
    const val MIN_EASE = 1.3
    const val LAPSE_EASE_PENALTY = 0.2
    const val LAPSE_INTERVAL_FACTOR = 0.2
    const val LAPSE_MAX_DAYS = 14.0
    const val HARD_FACTOR = 1.2
    const val HARD_EASE_PENALTY = 0.15
    const val EASY_BONUS = 1.3
    const val EASY_EASE_BONUS = 0.15
    const val MAX_DAYS = 365.0
    const val MASTERED_DAYS = 21.0
    const val FUZZ = 0.05

    const val STRUGGLE_ALPHA = 0.35
    const val STRUGGLE_WEIGHT = 0.4
    /** Struggle at/above which a word counts as "struggling" in dashboards. */
    const val STRUGGLING_THRESHOLD = 0.3

    // ---------------------------------------------------------------- struggle

    fun failureOf(r: Rating): Double = when (r) {
        Rating.AGAIN -> 1.0
        Rating.HARD -> 0.5
        Rating.GOOD, Rating.EASY -> 0.0
    }

    fun updatedStruggle(struggle: Double, r: Rating): Double =
        (struggle + STRUGGLE_ALPHA * (failureOf(r) - struggle)).coerceIn(0.0, 1.0)

    // ---------------------------------------------------------------- scheduling

    /** Returns the new state of [card] after answering [rating] at [now]. */
    fun schedule(card: CardState, rating: Rating, now: Long, zone: ZoneId = ZoneId.systemDefault()): CardState {
        val base = card.copy(
            totalReviews = card.totalReviews + 1,
            totalAgain = card.totalAgain + if (rating == Rating.AGAIN) 1 else 0,
            lastReviewedAt = now,
            introducedAt = if (card.introducedAt == 0L) now else card.introducedAt,
            struggle = updatedStruggle(card.struggle, rating),
            ease = if (card.ease < MIN_EASE) START_EASE else card.ease,
        )
        return when (card.phase) {
            CardPhase.NEW, CardPhase.LEARNING -> stepped(base, rating, now, zone, LEARNING_STEPS, relearning = false)
            CardPhase.RELEARNING -> stepped(base, rating, now, zone, RELEARNING_STEPS, relearning = true)
            CardPhase.REVIEW -> review(card, base, rating, now, zone)
        }
    }

    private fun stepped(
        c: CardState, r: Rating, now: Long, zone: ZoneId, steps: LongArray, relearning: Boolean,
    ): CardState {
        val phase = if (relearning) CardPhase.RELEARNING else CardPhase.LEARNING
        val step = c.step.coerceIn(0, steps.size - 1)
        val graduateDays = max(1.0, c.intervalDays) // relearning returns to the post-lapse interval
        return when (r) {
            Rating.AGAIN -> c.copy(phase = phase, step = 0, dueAt = now + steps[0])
            Rating.HARD -> {
                // Anki: HARD on the first step = average of the first two steps; otherwise repeat the step.
                val delay = if (step == 0 && steps.size > 1) (steps[0] + steps[1]) / 2 else steps[step]
                c.copy(phase = phase, step = step, dueAt = now + delay)
            }
            Rating.GOOD ->
                if (step + 1 < steps.size) c.copy(phase = phase, step = step + 1, dueAt = now + steps[step + 1])
                else graduate(c, now, zone, if (relearning) graduateDays else GRADUATING_DAYS)
            Rating.EASY -> graduate(c, now, zone, if (relearning) graduateDays + 1 else EASY_DAYS)
        }
    }

    private fun graduate(c: CardState, now: Long, zone: ZoneId, days: Double): CardState {
        val d = min(MAX_DAYS, max(1.0, days.roundToInt().toDouble()))
        return c.copy(phase = CardPhase.REVIEW, step = 0, intervalDays = d, reps = c.reps + 1, dueAt = dayStart(now, d.toLong(), zone))
    }

    private fun review(old: CardState, c: CardState, r: Rating, now: Long, zone: ZoneId): CardState {
        if (r == Rating.AGAIN) {
            return c.copy(
                phase = CardPhase.RELEARNING,
                step = 0,
                reps = 0,
                lapses = old.lapses + 1,
                ease = max(MIN_EASE, c.ease - LAPSE_EASE_PENALTY),
                intervalDays = (old.intervalDays * LAPSE_INTERVAL_FACTOR).roundToInt().toDouble().coerceIn(1.0, LAPSE_MAX_DAYS),
                dueAt = now + RELEARNING_STEPS[0],
            )
        }
        val days = reviewDays(old.copy(ease = c.ease), now)
        val (ease, d) = when (r) {
            Rating.HARD -> max(MIN_EASE, c.ease - HARD_EASE_PENALTY) to days[0]
            Rating.GOOD -> c.ease to days[1]
            else -> (c.ease + EASY_EASE_BONUS) to days[2]
        }
        return c.copy(
            phase = CardPhase.REVIEW, step = 0, ease = ease, intervalDays = d,
            reps = old.reps + 1, dueAt = dayStart(now, d.toLong(), zone),
        )
    }

    /** Whole-day intervals for HARD, GOOD, EASY (strictly increasing where the cap allows). */
    private fun reviewDays(old: CardState, now: Long): DoubleArray {
        val ivl = max(1.0, old.intervalDays)
        val late = max(0.0, (now - old.dueAt).toDouble() / DAY)
        // Raw SM-2 intervals with minimum growth so the buttons always differ.
        val hardRaw = max((ivl + late / 4) * HARD_FACTOR, ivl + 1)
        val goodRaw = max((ivl + late / 2) * old.ease, hardRaw + 1)
        val easyRaw = max((ivl + late) * old.ease * EASY_BONUS, goodRaw + 1)

        fun adjust(raw: Double, r: Rating): Double {
            val s = updatedStruggle(old.struggle, r)
            var x = raw * (1.0 - STRUGGLE_WEIGHT * s)
            if (x > 2.0) x *= 1.0 + (hash01(old.wordId, old.reps, old.totalReviews) * 2 - 1) * FUZZ
            return min(MAX_DAYS, max(1.0, x.roundToInt().toDouble()))
        }

        val h = adjust(hardRaw, Rating.HARD)
        val g = min(MAX_DAYS, max(adjust(goodRaw, Rating.GOOD), h + 1))
        val e = min(MAX_DAYS, max(adjust(easyRaw, Rating.EASY), g + 1))
        return doubleArrayOf(h, g, e)
    }

    // ---------------------------------------------------------------- mastery

    fun mastery(s: CardState): Mastery = when {
        s.phase == CardPhase.NEW || s.introducedAt == 0L -> Mastery.NEW
        s.phase == CardPhase.LEARNING || s.phase == CardPhase.RELEARNING -> Mastery.LEARNING
        s.intervalDays < MASTERED_DAYS -> Mastery.YOUNG
        else -> Mastery.MASTERED
    }

    /** 0..100 progress score of one word (used for lesson/level mastery bars). */
    fun masteryScore(s: CardState): Int = when (mastery(s)) {
        Mastery.NEW -> 0
        Mastery.LEARNING -> 20
        Mastery.YOUNG -> (40 + 60 * min(1.0, s.intervalDays / MASTERED_DAYS)).roundToInt().coerceAtMost(99)
        Mastery.MASTERED -> 100
    }

    // ---------------------------------------------------------------- formatting / time

    /** "1 min", "10 min", "5 h", "1 day", "3 days", "2 mo", "1.5 yr". */
    fun formatMillis(ms: Long): String {
        val m = max(1L, (ms.toDouble() / MINUTE).roundToLong())
        return when {
            m < 60 -> "$m min"
            m < 24 * 60 -> "${max(1L, (m / 60.0).roundToLong())} h"
            else -> formatDays(ms.toDouble() / DAY)
        }
    }

    fun formatDays(days: Double): String {
        val d = max(1L, days.roundToLong())
        return when {
            d == 1L -> "1 day"
            d < 31 -> "$d days"
            d < 365 -> "${trim(d / 30.0)} mo"
            else -> "${trim(d / 365.0)} yr"
        }
    }

    private fun trim(x: Double): String {
        val r = (x * 10).roundToLong() / 10.0
        return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
    }

    /** Human preview of when a state is next due, e.g. "10 min" or "3 days". */
    fun describeDue(s: CardState, now: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        if (s.phase == CardPhase.REVIEW) formatDays(max(1L, daysUntil(s.dueAt, now, zone)).toDouble())
        else formatMillis(max(MINUTE, s.dueAt - now))

    /** Epoch millis of local midnight [days] days after the day containing [now]. */
    fun dayStart(now: Long, days: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(days)
            .atStartOfDay(zone).toInstant().toEpochMilli()

    /** Calendar days from [now]'s local date to [t]'s local date (negative if in the past). */
    fun daysUntil(t: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(t).atZone(zone).toLocalDate().toEpochDay() -
            Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay()

    // ---------------------------------------------------------------- determinism helpers

    /** Deterministic pseudo-random number in [0, 1) from integer seeds. */
    fun hash01(a: Int, b: Int, c: Int = 0): Double {
        var x = (a * 73856093) xor (b * 19349663) xor (c * 83492791)
        x = (x xor (x ushr 16)) * 0x45d9f3b
        x = (x xor (x ushr 16)) * 0x45d9f3b
        x = x xor (x ushr 16)
        return (x.toLong() and 0xffffffffL) / 4294967296.0
    }

    /** ~35 % of REVIEW cards are asked EN -> LT, stable for a given word + reps. */
    fun useReverse(wordId: Int, reps: Int): Boolean = hash01(wordId, reps, 7) < 0.35
}
