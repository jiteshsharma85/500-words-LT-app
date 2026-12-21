package lt.zodziai.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lt.zodziai.app.data.Mastery
import lt.zodziai.app.ui.theme.Amber
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import lt.zodziai.app.ui.theme.SandDark
import lt.zodziai.app.ui.theme.SkyLight
import lt.zodziai.app.ui.theme.Terracotta
import kotlin.math.roundToInt

val CardShape = RoundedCornerShape(24.dp)

/** Soft-shadowed rounded white card used everywhere. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    shape: Shape = CardShape,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Brown.copy(alpha = 0.10f),
                spotColor = Brown.copy(alpha = 0.16f),
            )
            .clip(shape)
            .background(color)
            .padding(contentPadding),
        content = content,
    )
}

/** Animates from 0 to [target] the first time, and smoothly to any new target afterwards. */
@Composable
fun animatedFromZero(target: Float, durationMs: Int = 900, delayMs: Int = 0): Float {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target, tween(durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing))
    }
    return anim.value
}

@Composable
fun AnimatedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MintDeep,
    trackColor: Color = MintLight,
    height: Dp = 10.dp,
) {
    val p = animatedFromZero(progress.coerceIn(0f, 1f))
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (p > 0.001f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(p)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/** Multi-colour stacked bar, e.g. mastered / learning / new. Fractions should sum to <= 1. */
@Composable
fun SegmentedProgressBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    trackColor: Color = Sand,
    height: Dp = 14.dp,
) {
    val t = animatedFromZero(1f, durationMs = 1100)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
            .drawBehind {
                var x = 0f
                segments.forEach { (fraction, color) ->
                    val w = size.width * fraction.coerceIn(0f, 1f) * t
                    if (w > 0f) {
                        drawRect(color, topLeft = Offset(x, 0f), size = Size(w, size.height))
                        x += w
                    }
                }
            }
    )
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 12.dp,
    color: Color = MintDeep,
    trackColor: Color = MintLight,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = animatedFromZero(progress.coerceIn(0f, 1f), durationMs = 1100)
    Box(
        modifier.drawBehind {
            val s = strokeWidth.toPx()
            val arcSize = Size(size.width - s, size.height - s)
            val tl = Offset(s / 2, s / 2)
            drawArc(trackColor, 0f, 360f, false, topLeft = tl, size = arcSize, style = Stroke(s))
            if (p > 0f) {
                drawArc(color, -90f, 360f * p, false, topLeft = tl, size = arcSize, style = Stroke(s, cap = StrokeCap.Round))
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A flickering two-tone flame. Grey when the streak is 0. */
@Composable
fun StreakFlame(streak: Int, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val active = streak > 0
    val inf = rememberInfiniteTransition(label = "flame")
    val scale by inf.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flameScale",
    )
    val rot by inf.animateFloat(
        initialValue = -5f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flameRot",
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                if (active) {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rot
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Icon(
            Icons.Rounded.LocalFireDepartment,
            contentDescription = "Streak",
            tint = if (active) Terracotta else SandDark,
            modifier = Modifier.size(size),
        )
        if (active) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = Amber,
                modifier = Modifier
                    .size(size * 0.6f)
                    .padding(bottom = size * 0.04f),
            )
        }
    }
}

@Composable
fun CountUpText(
    target: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = "",
    durationMs: Int = 1000,
) {
    val v = animatedFromZero(target.toFloat(), durationMs)
    Text("$prefix${v.roundToInt()}$suffix", modifier = modifier, style = style, color = color)
}

/** Small pill: icon/emoji + text. */
@Composable
fun Pill(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = color,
        shape = CircleShape,
        shadowElevation = 2.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) { content() }
    }
}

@Composable
fun Tag(text: String, background: Color, contentColor: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

@Composable
fun PriorityBadge(priority: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (priority) {
        "Core" -> Brown to Color.White
        "Useful" -> Mint to BrownDark
        else -> SkyLight to BrownDark
    }
    Tag(priority, bg, fg, modifier)
}

@Composable
fun TypeTag(type: String, modifier: Modifier = Modifier) {
    Tag(type, Sand, Brown, modifier)
}

fun masteryColor(m: Mastery): Color = when (m) {
    Mastery.NEW -> SandDark
    Mastery.LEARNING -> Amber
    Mastery.YOUNG -> MintDeep
    Mastery.MASTERED -> Brown
}

fun masteryLabel(m: Mastery): String = when (m) {
    Mastery.NEW -> "New"
    Mastery.LEARNING -> "Learning"
    Mastery.YOUNG -> "Getting there"
    Mastery.MASTERED -> "Mastered"
}

@Composable
fun MasteryDot(mastery: Mastery, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(masteryColor(mastery))
    )
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, emoji: String? = null) {
    Text(
        text = if (emoji != null) "$emoji  $text" else text,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        color = BrownDark,
    )
}

/** Big stat tile used on stats + summary screens. */
@Composable
fun StatTile(
    value: @Composable () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    SoftCard(modifier = modifier, color = color, contentPadding = 16.dp) {
        value()
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
    }
}
