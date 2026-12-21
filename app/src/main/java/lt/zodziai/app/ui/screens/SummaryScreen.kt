package lt.zodziai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lt.zodziai.app.data.SessionSummary
import lt.zodziai.app.ui.MainViewModel
import lt.zodziai.app.ui.components.ConfettiBurst
import lt.zodziai.app.ui.components.CountUpText
import lt.zodziai.app.ui.components.SoftCard
import lt.zodziai.app.ui.components.StatTile
import lt.zodziai.app.ui.components.StreakFlame
import lt.zodziai.app.ui.theme.Amber
import lt.zodziai.app.ui.theme.AmberLight
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import lt.zodziai.app.ui.theme.Terracotta
import kotlin.random.Random

private val cheers = listOf(
    "Puiku!" to "Great!",
    "Šaunu!" to "Awesome!",
    "Nuostabu!" to "Wonderful!",
)

@Composable
fun SummaryScreen(
    vm: MainViewModel,
    onContinue: () -> Unit,
    onPracticeTricky: () -> Unit,
) {
    // Keep showing the last summary while this screen animates out (the VM clears it on continue).
    val cache = remember { arrayOfNulls<SessionSummary>(1) }
    vm.summary?.let { cache[0] = it }
    val summary = cache[0]
    if (summary == null) {
        LaunchedEffect(Unit) { onContinue() }
        return
    }
    BackHandler { onContinue() }
    val cheerIndex by rememberSaveable { mutableIntStateOf(Random.nextInt(cheers.size)) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Mint, 0.45f to Cream))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Hero(cheers[cheerIndex].first, cheers[cheerIndex].second, summary)
            Spacer(Modifier.height(24.dp))
            StatsGrid(summary)
            Banners(summary)
            HardestWords(summary)
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brown),
            ) {
                Text("Continue", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPracticeTricky,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = Terracotta)
                Spacer(Modifier.width(8.dp))
                Text("Practice tricky words", color = Brown, style = MaterialTheme.typography.titleSmall)
            }
        }
        ConfettiBurst(Modifier.fillMaxSize(), key = summary)
    }
}

@Composable
private fun Hero(title: String, subtitle: String, summary: SessionSummary) {
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(112.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (summary.levelCompleted != null) "🏆" else if (summary.goalMetToday) "🎉" else "⭐", style = MaterialTheme.typography.displayMedium)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.displaySmall,
            color = Brown,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        )
        Text("($subtitle)", style = MaterialTheme.typography.titleMedium, color = BrownDark)
        if (summary.goalMetToday) {
            Spacer(Modifier.height(6.dp))
            Text("Daily goal complete ✔", style = MaterialTheme.typography.labelLarge, color = BrownDark)
        }
    }
}

@Composable
private fun StatsGrid(s: SessionSummary) {
    val accuracy = if (s.reviewed > 0) (s.correct * 100 / s.reviewed) else 0
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                value = { CountUpText(s.reviewed, style = MaterialTheme.typography.headlineMedium, color = BrownDark) },
                label = "Cards reviewed",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                value = { CountUpText(accuracy, style = MaterialTheme.typography.headlineMedium, color = BrownDark, suffix = "%") },
                label = "Accuracy",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                value = { CountUpText(s.newLearned, style = MaterialTheme.typography.headlineMedium, color = BrownDark) },
                label = "New words",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                value = {
                    CountUpText(s.xpGained, style = MaterialTheme.typography.headlineMedium, color = Amber, prefix = "+", suffix = " XP")
                },
                label = "Experience",
                modifier = Modifier.weight(1f),
                color = AmberLight,
            )
        }
        SoftCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StreakFlame(s.streak, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${s.streak}-day streak",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrownDark,
                    )
                    Text(
                        if (s.goalMetToday) "Streak safe for today. Iki rytojaus! (See you tomorrow!)"
                        else "Learn your daily new words to keep the flame alive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun Banners(s: SessionSummary) {
    s.levelCompleted?.let { lvl ->
        Spacer(Modifier.height(12.dp))
        Banner("🏆", "Level $lvl complete!", if (lvl >= 20) "You walked the whole path! Valio! (Hooray!)" else "Level ${lvl + 1} is now unlocked. Valio! (Hooray!)", Brown, Color.White)
    }
    s.lessonCompleted?.let { (lvl, lesson) ->
        Spacer(Modifier.height(12.dp))
        Banner("📗", "Lesson $lvl.$lesson complete!", "5 new words in your pocket.", MintLight, BrownDark)
    }
}

@Composable
private fun Banner(emoji: String, title: String, subtitle: String, bg: Color, fg: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = fg)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun HardestWords(s: SessionSummary) {
    if (s.hardestWords.isEmpty()) return
    Spacer(Modifier.height(16.dp))
    SoftCard(Modifier.fillMaxWidth()) {
        Text("Tricky this time", style = MaterialTheme.typography.titleMedium, color = BrownDark)
        Text("We'll show these again soon", style = MaterialTheme.typography.bodySmall, color = Muted)
        Spacer(Modifier.height(8.dp))
        s.hardestWords.forEachIndexed { i, w ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Terracotta)
                )
                Spacer(Modifier.width(10.dp))
                Text(w.lt, style = MaterialTheme.typography.titleSmall, color = Brown, modifier = Modifier.width(110.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(w.en, style = MaterialTheme.typography.bodyMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
            }
            if (i < s.hardestWords.lastIndex) HorizontalDivider(color = Sand)
        }
    }
}
