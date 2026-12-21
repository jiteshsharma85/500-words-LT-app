package lt.zodziai.app.ui

import android.graphics.Bitmap
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import lt.zodziai.app.ZodziaiApp
import lt.zodziai.app.data.Rating
import lt.zodziai.app.data.SessionRequest
import lt.zodziai.app.data.StudyEngine
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders README screenshots. Skipped unless SCREENSHOT_DIR is set:
 *   SCREENSHOT_DIR=$PWD/screenshots ./gradlew :app:testDebugUnitTest --tests '*ScreenshotsTest*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotsTest {

    private val outDir: String? = System.getenv("SCREENSHOT_DIR")

    @get:Rule
    val rule = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        var bmp: Bitmap? = null
        scenario.onActivity { a ->
            val v = a.window.decorView
            bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(android.graphics.Canvas(it)) }
        }
        val out = bmp!!
        File(outDir!!).mkdirs()
        File(outDir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun text(t: String, sub: Boolean = true) = rule.onAllNodesWithText(t, substring = sub).onFirst()

    @Test
    fun captureScreens() {
        assumeTrue(outDir != null)
        val app = ApplicationProvider.getApplicationContext<ZodziaiApp>()

        seedLearnerHistory(app)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()

        shot("1_home")
        text("Levels").performClick(); shot("2_levels")
        text("Stats").performClick(); shot("5_stats")
        text("Settings").performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Buy me a coffee"))
        shot("6_settings")
        text("Learn").performClick()
        text("Start today").performClick()
        text("Hint", false).performClick(); text("Hint", false).performClick(); shot("3_card_hint")
        text("Show answer").performClick(); rule.mainClock.advanceTimeBy(2000)
        repeat(2) {
            rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeLeft() }
            rule.mainClock.advanceTimeBy(800)
        }
        shot("4_card_answer")
    }
}

/** Writes 6 days of realistic study history and swaps it into the app's engine. */
internal fun seedLearnerHistory(app: ZodziaiApp) {
    // A learner who studied for the past 6 days.
    val dayMs = 24 * 3600 * 1000L
    var t = System.currentTimeMillis() - 6 * dayMs
    val past = StudyEngine(app, clock = { t })
    past.resetProgress()
    repeat(6) {
        val s = past.startSession(SessionRequest.Daily)
        var n = 0
        while (!s.isFinished()) {
            val c = s.current()!!
            s.answer(if (c.word.id % 7 == 0 && n++ % 3 != 0) Rating.AGAIN else if (c.word.id % 3 == 0) Rating.EASY else Rating.GOOD)
            t += 20_000
        }
        s.finish()
        t += dayMs - 10 * 60_000
    }
    ZodziaiApp::class.java.getDeclaredField("study").apply { isAccessible = true }.set(app, StudyEngine(app))
}
