package lt.zodziai.app.data

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.util.TreeMap

/** Mutable per-day counters (key = yyyy-MM-dd). */
class DayCounts(var reviews: Int = 0, var correct: Int = 0, var newWords: Int = 0)

/**
 * All learner progress, persisted as one small JSON file (atomic temp-file + rename).
 * Not thread-safe by itself: StudyEngine serialises access.
 */
class ProgressStore(private val file: File) {
    val cards = HashMap<Int, CardState>()
    val days = TreeMap<String, DayCounts>()
    var settings = Settings()
    var xp = 0
    var streak = 0                 // length of the streak ending on lastGoalDate
    var bestStreak = 0
    var lastGoalDate: String? = null

    fun day(date: String): DayCounts = days.getOrPut(date) { DayCounts() }

    fun load() {
        clearProgress()
        settings = Settings()
        if (!file.exists()) return
        try {
            parse(JSONObject(file.readText(Charsets.UTF_8)))
        } catch (e: Exception) {
            Log.w(TAG, "Progress file unreadable, starting fresh", e)
            clearProgress()
            settings = Settings()
            runCatching { file.copyTo(File(file.parentFile, file.name + ".corrupt"), overwrite = true) }
        }
    }

    fun clearProgress() {
        cards.clear(); days.clear()
        xp = 0; streak = 0; bestStreak = 0; lastGoalDate = null
    }

    fun save() {
        try {
            pruneOldDays()
            val tmp = File(file.parentFile, file.name + ".tmp")
            FileOutputStream(tmp).use { out ->
                out.write(toJson().toString().toByteArray(Charsets.UTF_8))
                out.fd.sync()
            }
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save progress", e)
        }
    }

    private fun pruneOldDays() {
        val cutoff = LocalDate.now().minusDays(400).toString()
        while (days.isNotEmpty() && days.firstKey() < cutoff) days.pollFirstEntry()
    }

    // ---------------------------------------------------------------- JSON

    private fun toJson(): JSONObject = JSONObject().apply {
        put("v", 1)
        put("xp", xp)
        put("streak", streak)
        put("best", bestStreak)
        put("lastGoal", lastGoalDate ?: JSONObject.NULL)
        put("settings", JSONObject().apply {
            put("dailyNewGoal", settings.dailyNewGoal)
            put("remindersOn", settings.remindersOn)
            put("reminderHour", settings.reminderHour)
            put("reminderMinute", settings.reminderMinute)
            put("reverseCards", settings.reverseCards)
            put("autoPlayAudio", settings.autoPlayAudio)
        })
        put("cards", JSONArray().apply {
            cards.values.forEach { c ->
                if (c.phase == CardPhase.NEW && c.introducedAt == 0L) return@forEach
                put(JSONObject().apply {
                    put("id", c.wordId); put("p", c.phase.name); put("due", c.dueAt)
                    put("ivl", c.intervalDays); put("ease", c.ease); put("reps", c.reps)
                    put("lapses", c.lapses); put("step", c.step); put("tr", c.totalReviews)
                    put("ta", c.totalAgain); put("last", c.lastReviewedAt); put("intro", c.introducedAt)
                    put("str", c.struggle)
                })
            }
        })
        put("days", JSONObject().apply {
            days.forEach { (k, d) -> put(k, JSONArray().put(d.reviews).put(d.correct).put(d.newWords)) }
        })
    }

    private fun parse(o: JSONObject) {
        xp = o.optInt("xp", 0).coerceAtLeast(0)
        streak = o.optInt("streak", 0).coerceAtLeast(0)
        bestStreak = o.optInt("best", 0).coerceAtLeast(streak)
        lastGoalDate = if (o.isNull("lastGoal")) null else o.optString("lastGoal").takeIf { isDate(it) }

        o.optJSONObject("settings")?.let { s ->
            val d = Settings()
            settings = sanitize(
                Settings(
                    dailyNewGoal = s.optInt("dailyNewGoal", d.dailyNewGoal),
                    remindersOn = s.optBoolean("remindersOn", d.remindersOn),
                    reminderHour = s.optInt("reminderHour", d.reminderHour),
                    reminderMinute = s.optInt("reminderMinute", d.reminderMinute),
                    reverseCards = s.optBoolean("reverseCards", d.reverseCards),
                    autoPlayAudio = s.optBoolean("autoPlayAudio", d.autoPlayAudio),
                )
            )
        }

        o.optJSONArray("cards")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                try {
                    val id = c.getInt("id")
                    val phase = runCatching { CardPhase.valueOf(c.optString("p")) }.getOrDefault(CardPhase.NEW)
                    cards[id] = CardState(
                        wordId = id,
                        phase = phase,
                        dueAt = c.optLong("due", 0L),
                        intervalDays = c.optDouble("ivl", 0.0).finiteOr(0.0).coerceIn(0.0, 365.0),
                        ease = c.optDouble("ease", 2.5).finiteOr(2.5).coerceIn(1.3, 5.0),
                        reps = c.optInt("reps", 0),
                        lapses = c.optInt("lapses", 0),
                        step = c.optInt("step", 0).coerceAtLeast(0),
                        totalReviews = c.optInt("tr", 0),
                        totalAgain = c.optInt("ta", 0),
                        lastReviewedAt = c.optLong("last", 0L),
                        introducedAt = c.optLong("intro", 0L),
                        struggle = c.optDouble("str", 0.0).finiteOr(0.0).coerceIn(0.0, 1.0),
                    )
                } catch (_: Exception) {
                    // skip one bad card, keep the rest
                }
            }
        }

        o.optJSONObject("days")?.let { d ->
            d.keys().forEach { k ->
                val a = d.optJSONArray(k) ?: return@forEach
                if (isDate(k)) days[k] = DayCounts(a.optInt(0), a.optInt(1), a.optInt(2))
            }
        }
    }

    private fun Double.finiteOr(d: Double) = if (isNaN() || isInfinite()) d else this

    private fun isDate(s: String) = runCatching { LocalDate.parse(s) }.isSuccess

    companion object {
        private const val TAG = "ProgressStore"

        fun sanitize(s: Settings) = s.copy(
            dailyNewGoal = s.dailyNewGoal.coerceIn(5, 25),
            reminderHour = s.reminderHour.coerceIn(0, 23),
            reminderMinute = s.reminderMinute.coerceIn(0, 59),
        )
    }
}
