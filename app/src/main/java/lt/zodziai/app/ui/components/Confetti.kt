package lt.zodziai.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import lt.zodziai.app.ui.theme.Amber
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownLight
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.Sky
import lt.zodziai.app.ui.theme.Terracotta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private class ConfettiParticle(
    val angle: Float,
    val speed: Float,     // fraction of canvas width per second
    val color: Color,
    val sizeDp: Float,
    val spin: Float,      // turns per second
    val startRotation: Float,
    val wobbleFreq: Float,
    val wobbleAmp: Float,
    val circle: Boolean,
    val originX: Float,   // 0..1 jitter around centre
)

private val confettiColors = listOf(Mint, MintDeep, Brown, BrownLight, Amber, Terracotta, Sky, Color.White)

/**
 * A celebratory confetti burst drawn on a Canvas (no library). Plays once per [key].
 * Draw it as an overlay; it ignores touches.
 */
@Composable
fun ConfettiBurst(modifier: Modifier = Modifier, key: Any = Unit, count: Int = 140, durationMs: Int = 3200) {
    val particles = remember(key) {
        List(count) {
            ConfettiParticle(
                angle = (-PI / 2 + (Random.nextFloat() - 0.5f) * PI * 0.95).toFloat(),
                speed = 0.55f + Random.nextFloat() * 1.25f,
                color = confettiColors.random(),
                sizeDp = 6f + Random.nextFloat() * 7f,
                spin = (Random.nextFloat() - 0.5f) * 3f,
                startRotation = Random.nextFloat() * 360f,
                wobbleFreq = 2f + Random.nextFloat() * 5f,
                wobbleAmp = 6f + Random.nextFloat() * 18f,
                circle = Random.nextFloat() < 0.25f,
                originX = (Random.nextFloat() - 0.5f) * 0.2f,
            )
        }
    }
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMs, easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val seconds = t * durationMs / 1000f
        val drag = 1.6f
        val travel = (1f - exp(-drag * seconds)) / drag   // integral of decaying velocity
        val gravity = size.height * 0.55f
        val fade = if (t > 0.7f) (1f - (t - 0.7f) / 0.3f) else 1f
        particles.forEach { p ->
            val ox = size.width * (0.5f + p.originX)
            val oy = size.height * 0.38f
            val x = ox + cos(p.angle) * p.speed * size.width * travel +
                sin(seconds * p.wobbleFreq) * p.wobbleAmp * density * 0.5f
            val y = oy + sin(p.angle) * p.speed * size.width * travel + 0.5f * gravity * seconds * seconds
            val s = p.sizeDp * density
            val c = p.color.copy(alpha = fade.coerceIn(0f, 1f))
            if (p.circle) {
                drawCircle(c, radius = s / 2.4f, center = Offset(x, y))
            } else {
                rotate(p.startRotation + p.spin * 360f * seconds, pivot = Offset(x, y)) {
                    // Squash width over time for a fluttering paper effect.
                    val flutter = 0.35f + 0.65f * kotlin.math.abs(cos(seconds * p.wobbleFreq))
                    drawRect(
                        c,
                        topLeft = Offset(x - s * flutter / 2, y - s / 4),
                        size = Size(s * flutter, s / 2),
                    )
                }
            }
        }
    }
}
