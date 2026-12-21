package lt.zodziai.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lt.zodziai.app.data.CardState
import lt.zodziai.app.data.DayStat
import lt.zodziai.app.data.Word
import lt.zodziai.app.ui.MainViewModel
import lt.zodziai.app.ui.components.AnimatedProgressBar
import lt.zodziai.app.ui.components.CountUpText
import lt.zodziai.app.ui.components.LegendDot
import lt.zodziai.app.ui.components.SectionTitle
import lt.zodziai.app.ui.components.SegmentedProgressBar
import lt.zodziai.app.ui.components.SoftCard
import lt.zodziai.app.ui.components.StatTile
import lt.zodziai.app.ui.components.WordDetailSheet
import lt.zodziai.app.ui.components.animatedFromZero
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.BrownLight
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import lt.zodziai.app.ui.theme.SandDark
import lt.zodziai.app.ui.theme.Terracotta
import lt.zodziai.app.ui.theme.TerracottaLight
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen(vm: MainViewModel) {
    val stats = vm.stats
    val d = vm.dashboard
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var selectedWordId by rememberSaveable { mutableIntStateOf(-1) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Your progress", style = MaterialTheme.typography.headlineLarge, color = Brown)
                Text("Small steps every day add up — žingsnis po žingsnio.", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    value = { CountUpText(stats.accuracyPercent, style = MaterialTheme.typography.headlineSmall, color = BrownDark, suffix = "%") },
                    label = "Accuracy",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = { CountUpText(stats.totalReviews, style = MaterialTheme.typography.headlineSmall, color = BrownDark) },
                    label = "Reviews",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = { CountUpText(d.bestStreak, style = MaterialTheme.typography.headlineSmall, color = BrownDark, suffix = "🔥") },
                    label = "Best streak",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item { HistoryChart(stats.last14Days) }
        item { ForecastCard(stats.forecast7Days) }
        item { PriorityCard(stats.byPriority) }
        item {
            SectionTitle("Words you struggle with", emoji = "🎯")
        }
        if (stats.strugglingWords.isEmpty()) {
            item {
                SoftCard(Modifier.fillMaxWidth()) {
                    Text("No tricky words yet — nice work! 🌿", style = MaterialTheme.typography.bodyLarge, color = Ink)
                    Text("Words you forget will appear here so you can give them extra love.", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        } else {
            item {
                SoftCard(Modifier.fillMaxWidth(), contentPadding = 8.dp) {
                    stats.strugglingWords.forEachIndexed { i, (word, state) ->
                        StruggleRow(word, state, onClick = { selectedWordId = word.id })
                        if (i < stats.strugglingWords.lastIndex) {
                            HorizontalDivider(color = Sand, modifier = Modifier.padding(horizontal = 12.dp))
                        }
                    }
                }
            }
        }
    }

    val selected = if (selectedWordId >= 0) vm.wordById(selectedWordId) else null
    if (selected != null) {
        WordDetailSheet(
            word = selected,
            mastery = vm.masteryOf(selected.id),
            pronKeys = vm.pronunciationKey,
            ttsReady = vm.speaker.ready,
            onSpeak = { text, slow -> vm.speaker.speak(text, slow) },
            onDismiss = { selectedWordId = -1 },
        )
    }
}

@Composable
private fun HistoryChart(days: List<DayStat>) {
    val grow = animatedFromZero(1f, durationMs = 1000)
    val max = (days.maxOfOrNull { it.reviews } ?: 0).coerceAtLeast(1)
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Last 14 days", Modifier.weight(1f))
            Text("${days.sumOf { it.reviews }} reviews", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
        Spacer(Modifier.height(16.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val n = days.size.coerceAtLeast(1)
            val gap = 6.dp.toPx()
            val bw = (size.width - gap * (n - 1)) / n
            val radius = CornerRadius(bw / 3, bw / 3)
            days.forEachIndexed { i, day ->
                val x = i * (bw + gap)
                if (day.reviews == 0) {
                    drawRoundRect(
                        Sand,
                        topLeft = Offset(x, size.height - 4.dp.toPx()),
                        size = Size(bw, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                } else {
                    val h = size.height * day.reviews / max * grow
                    val ch = size.height * day.correct.coerceAtMost(day.reviews) / max * grow
                    drawRoundRect(
                        BrownLight,
                        topLeft = Offset(x, size.height - h),
                        size = Size(bw, h),
                        cornerRadius = radius,
                    )
                    if (ch > 0f) {
                        drawRoundRect(
                            MintDeep,
                            topLeft = Offset(x, size.height - ch),
                            size = Size(bw, ch),
                            cornerRadius = radius,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEachIndexed { i, day ->
                val label = runCatching { LocalDate.parse(day.date).dayOfMonth.toString() }.getOrDefault("")
                Text(
                    if (i == days.lastIndex) "•" else if (i % 2 == days.lastIndex % 2) label else "",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (i == days.lastIndex) Brown else Muted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(MintDeep, "Correct")
            LegendDot(BrownLight, "Missed")
        }
    }
}

@Composable
private fun ForecastCard(forecast: List<Int>) {
    val grow = animatedFromZero(1f, durationMs = 1000, delayMs = 150)
    val max = (forecast.maxOrNull() ?: 0).coerceAtLeast(1)
    val today = LocalDate.now()
    SoftCard(Modifier.fillMaxWidth()) {
        SectionTitle("Coming up · next 7 days")
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            forecast.forEachIndexed { i, count ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text("$count", style = MaterialTheme.typography.labelSmall, color = BrownDark, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    val frac = (count.toFloat() / max * grow).coerceIn(0.04f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(frac * 0.75f)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(if (i == 0) Brown else Mint)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (i == 0) "Today" else today.plusDays(i.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PriorityCard(byPriority: Map<String, Triple<Int, Int, Int>>) {
    val order = listOf("Core", "Useful", "Recognise")
    val keys = order.filter { it in byPriority } + byPriority.keys.filter { it !in order }
    SoftCard(Modifier.fillMaxWidth()) {
        SectionTitle("By priority")
        Spacer(Modifier.height(4.dp))
        keys.forEach { key ->
            val (mastered, learning, total) = byPriority.getValue(key)
            val t = total.coerceAtLeast(1)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(key, style = MaterialTheme.typography.titleSmall, color = BrownDark, modifier = Modifier.weight(1f))
                Text(
                    "$mastered mastered · $learning learning · $total",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                )
            }
            Spacer(Modifier.height(6.dp))
            SegmentedProgressBar(
                segments = listOf(mastered.toFloat() / t to Brown, learning.toFloat() / t to MintDeep),
                height = 10.dp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(Brown, "Mastered")
            LegendDot(MintDeep, "Learning")
            LegendDot(SandDark, "Not yet")
        }
    }
}

@Composable
private fun StruggleRow(word: Word, state: CardState, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(word.lt, style = MaterialTheme.typography.titleMedium, color = Brown, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(word.en, style = MaterialTheme.typography.bodySmall, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.width(96.dp), horizontalAlignment = Alignment.End) {
            Text(
                "${state.lapses} lapse${if (state.lapses == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
            )
            Spacer(Modifier.height(4.dp))
            AnimatedProgressBar(
                progress = state.struggle.toFloat(),
                color = Terracotta,
                trackColor = TerracottaLight,
                height = 6.dp,
            )
        }
    }
}
