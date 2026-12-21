package lt.zodziai.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lt.zodziai.app.data.Dashboard
import lt.zodziai.app.data.LessonInfo
import lt.zodziai.app.data.SessionRequest
import lt.zodziai.app.data.Word
import lt.zodziai.app.ui.MainViewModel
import lt.zodziai.app.ui.components.CountUpText
import lt.zodziai.app.ui.components.LegendDot
import lt.zodziai.app.ui.components.MasteryDot
import lt.zodziai.app.ui.components.Pill
import lt.zodziai.app.ui.components.ProgressRing
import lt.zodziai.app.ui.components.SectionTitle
import lt.zodziai.app.ui.components.SegmentedProgressBar
import lt.zodziai.app.ui.components.SoftCard
import lt.zodziai.app.ui.components.StreakFlame
import lt.zodziai.app.ui.theme.Amber
import lt.zodziai.app.ui.theme.AmberLight
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.BrownLight
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import java.time.LocalTime

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onStartSession: (SessionRequest) -> Unit,
) {
    val d = vm.dashboard
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to MintLight, 0.35f to Cream)),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Greeting(d) }
        item { GoalCard(d) }
        item {
            StartSessionCard(d, onClick = { onStartSession(SessionRequest.Daily) })
        }
        item { QuickChips(d, onStartSession) }
        d.nextLesson?.let { next ->
            item { NextUpCard(next, vm, onStudy = { onStartSession(SessionRequest.Lesson(next.level, next.lesson)) }) }
        }
        item {
            WordOfTheDayCard(
                word = d.wordOfTheDay,
                ttsReady = vm.speaker.ready,
                onSpeak = { vm.speaker.speak(it) },
            )
        }
        item { OverallProgressCard(d) }
    }
}

private fun timeGreeting(): String {
    val h = LocalTime.now().hour
    return when (h) {
        in 5..11 -> "Labas rytas! (Good morning)"
        in 12..17 -> "Laba diena! (Good afternoon)"
        else -> "Labas vakaras! (Good evening)"
    }
}

@Composable
private fun Greeting(d: Dashboard) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Labas! 👋", style = MaterialTheme.typography.headlineLarge, color = Brown)
                Text(timeGreeting(), style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            Pill(color = Color.White) {
                StreakFlame(d.streak, size = 26.dp)
                Column {
                    Text("${d.streak}", style = MaterialTheme.typography.titleMedium, color = BrownDark, fontWeight = FontWeight.ExtraBold)
                    Text(if (d.streak == 1) "day" else "days", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(color = AmberLight) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Amber, modifier = Modifier.size(20.dp))
                CountUpText(d.xp, style = MaterialTheme.typography.titleSmall, color = BrownDark, suffix = " XP")
            }
            Pill(color = Color.White, modifier = Modifier.weight(1f, fill = false)) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = BrownLight, modifier = Modifier.size(18.dp))
                Text(
                    d.xpLevelName,
                    style = MaterialTheme.typography.labelLarge,
                    color = BrownDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GoalCard(d: Dashboard) {
    val goal = d.dailyGoal.coerceAtLeast(5)
    val progress = (d.newToday.toFloat() / goal).coerceIn(0f, 1f)
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = progress,
                modifier = Modifier.size(96.dp),
                strokeWidth = 11.dp,
                color = if (d.goalMetToday) Brown else MintDeep,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${d.newToday.coerceAtMost(999)}/$goal",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrownDark,
                    )
                    Text("new", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text("Today's goal", style = MaterialTheme.typography.titleMedium, color = BrownDark)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (d.goalMetToday) "Goal reached — šaunu! 🎉 Extra words are a bonus."
                    else "Learn ${(goal - d.newToday).coerceAtLeast(0)} more new word${if (goal - d.newToday == 1) "" else "s"} to keep your streak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink,
                )
                Spacer(Modifier.height(6.dp))
                Text("Reviewed today: ${d.reviewedToday}", style = MaterialTheme.typography.labelMedium, color = Muted)
            }
        }
    }
}

@Composable
private fun StartSessionCard(d: Dashboard, onClick: () -> Unit) {
    val newPlanned = (d.dailyGoal - d.newToday).coerceAtLeast(0).coerceAtMost(d.newRemaining)
    val inf = rememberInfiniteTransition(label = "startPulse")
    val pulse by inf.animateFloat(
        initialValue = 1f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Brown,
        shadowElevation = 10.dp,
    ) {
        Box(
            Modifier.background(
                Brush.linearGradient(listOf(Brown, BrownDark))
            )
        ) {
            Row(
                Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Start today's session",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            d.dueNow == 0 && newPlanned == 0 -> "All caught up · extra practice"
                            else -> "${d.dueNow} review${if (d.dueNow == 1) "" else "s"} due · $newPlanned new word${if (newPlanned == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Mint,
                    )
                }
                Box(
                    Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .clip(CircleShape)
                        .background(Mint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BrownDark, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickChips(d: Dashboard, onStartSession: (SessionRequest) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (d.strugglingCount > 0) {
            AssistChip(
                onClick = { onStartSession(SessionRequest.Tricky) },
                label = { Text("Tricky words (${d.strugglingCount})") },
                leadingIcon = { Icon(Icons.Rounded.Psychology, null, Modifier.size(18.dp)) },
                shape = CircleShape,
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = Color.White,
                    labelColor = BrownDark,
                    leadingIconContentColor = MaterialTheme.colorScheme.error,
                ),
            )
        }
        AssistChip(
            onClick = { onStartSession(SessionRequest.DueOnly) },
            enabled = d.dueNow > 0,
            label = { Text(if (d.dueNow > 0) "Review due only (${d.dueNow})" else "Nothing due") },
            leadingIcon = { Icon(Icons.Rounded.Replay, null, Modifier.size(18.dp)) },
            shape = CircleShape,
            colors = AssistChipDefaults.assistChipColors(
                containerColor = Color.White,
                labelColor = BrownDark,
                leadingIconContentColor = MintDeep,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextUpCard(next: LessonInfo, vm: MainViewModel, onStudy: () -> Unit) {
    SoftCard(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onStudy)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Next up", style = MaterialTheme.typography.labelLarge, color = MintDeep)
                Text(
                    "Level ${next.level} · Lesson ${next.lesson}",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrownDark,
                )
            }
            Text("${next.words.size} words", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            next.words.forEach { w ->
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(MintLight)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MasteryDot(vm.masteryOf(w.id), size = 8.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(w.lt, style = MaterialTheme.typography.labelLarge, color = BrownDark)
                }
            }
        }
    }
}

@Composable
private fun WordOfTheDayCard(word: Word, ttsReady: Boolean, onSpeak: (String) -> Unit) {
    SoftCard(Modifier.fillMaxWidth(), color = Mint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("☀️ Word of the day", style = MaterialTheme.typography.labelLarge, color = BrownDark, modifier = Modifier.weight(1f))
            IconButton(onClick = { onSpeak(word.lt) }, enabled = ttsReady) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Play", tint = if (ttsReady) BrownDark else Muted)
            }
        }
        Text(word.lt, style = MaterialTheme.typography.displaySmall, color = Brown, fontWeight = FontWeight.ExtraBold)
        Text(word.en, style = MaterialTheme.typography.titleMedium, color = Ink)
        Spacer(Modifier.height(10.dp))
        Text(
            word.anchor,
            style = MaterialTheme.typography.bodyMedium,
            color = BrownDark,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.6f))
                .padding(12.dp),
        )
    }
}

@Composable
private fun OverallProgressCard(d: Dashboard) {
    val total = d.totalWords.coerceAtLeast(1)
    val newCount = (d.totalWords - d.mastered - d.learning).coerceAtLeast(0)
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            SectionTitle("Your journey", Modifier.weight(1f))
            Text(
                "${d.mastered + d.learning} / ${d.totalWords} started",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
            )
        }
        Spacer(Modifier.height(12.dp))
        SegmentedProgressBar(
            segments = listOf(
                d.mastered.toFloat() / total to Brown,
                d.learning.toFloat() / total to MintDeep,
            ),
            trackColor = Sand,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot(Brown, "Mastered ${d.mastered}")
            LegendDot(MintDeep, "Learning ${d.learning}")
            LegendDot(Sand, "New $newCount")
        }
    }
}
