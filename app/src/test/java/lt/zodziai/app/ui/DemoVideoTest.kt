package lt.zodziai.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import lt.zodziai.app.ZodziaiApp
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the website demo video as PNG frames (24 fps) from the real app UI.
 * Skipped unless DEMO_FRAMES_DIR is set; encode the frames with ffmpeg afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
class DemoVideoTest {

    private val outDir: String? = System.getenv("DEMO_FRAMES_DIR")
    private val frameMs = 1000L / 24

    @get:Rule
    val rule = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private var frame = 0

    /** Touch indicator: centre in px and the frame it started on. */
    private var touch: Pair<Offset, Int>? = null
    private var swipe: Pair<Offset, Int>? = null
    private val touchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x553B2A1F }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x993B2A1F.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f
    }

    private fun capture() {
        var bmp: Bitmap? = null
        scenario.onActivity { a ->
            val v = a.window.decorView
            bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { b ->
                val c = Canvas(b)
                v.draw(c)
                touch?.let { (p, f0) ->
                    val k = frame - f0
                    if (k in 0..9) {
                        c.drawCircle(p.x, p.y, 34f, touchPaint)
                        c.drawCircle(p.x, p.y, 34f + k * 6f, ringPaint.apply { alpha = 160 - k * 15 })
                    }
                }
                swipe?.let { (p, f0) ->
                    val k = frame - f0
                    if (k in 0..8) c.drawCircle(p.x - k * 40f, p.y, 34f, touchPaint)
                }
            }
        }
        File(outDir, "f_%04d.png".format(frame++)).outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    private fun hold(ms: Long) = repeat((ms / frameMs).toInt()) {
        rule.mainClock.advanceTimeBy(frameMs)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(frameMs, java.util.concurrent.TimeUnit.MILLISECONDS)
        capture()
    }

    private fun center(n: SemanticsNodeInteraction): Offset {
        val r = n.fetchSemanticsNode().boundsInWindow
        return Offset((r.left + r.right) / 2, (r.top + r.bottom) / 2)
    }

    /** Shows a finger press for a few frames, then clicks. */
    private fun tap(n: SemanticsNodeInteraction, after: Long) {
        touch = center(n) to frame
        hold(250)
        n.performClick()
        hold(after)
    }

    private fun text(t: String, sub: Boolean = true) = rule.onAllNodesWithText(t, substring = sub).onFirst()

    @Test
    fun recordDemo() {
        assumeTrue(outDir != null)
        File(outDir!!).mkdirs()
        val app = ApplicationProvider.getApplicationContext<ZodziaiApp>()
        seedLearnerHistory(app)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false

        hold(1600)                                     // home: streak, XP, goal
        tap(text("Start today"), 1100)                 // open the session
        tap(text("Hint", false), 1100)                 // reveal a hint
        tap(text("Show answer", false), 1700)                 // flip the card
        repeat(2) {                                    // swipe through the answer tabs
            val card = rule.onAllNodes(hasScrollAction()).onFirst()
            swipe = (center(card) + Offset(160f, 0f)) to frame
            hold(330)
            card.performTouchInput { swipeLeft() }
            hold(1000)
        }
        tap(text("Good", false), 1300)                 // rate it, next card slides in
        tap(text("Show answer", false), 1300)
        tap(text("Easy", false), 1100)
        tap(rule.onNode(hasContentDescription("Quit session")), 700)
        tap(text("Quit session", false), 2600)          // summary with confetti
        tap(text("Continue", false), 1400)             // back home: goal ring moved
    }
}
