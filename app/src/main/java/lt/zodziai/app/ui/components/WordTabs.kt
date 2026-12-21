package lt.zodziai.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lt.zodziai.app.data.Mastery
import lt.zodziai.app.data.PronKey
import lt.zodziai.app.data.Word
import lt.zodziai.app.ui.theme.AmberLight
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import lt.zodziai.app.ui.theme.SkyLight
import lt.zodziai.app.ui.theme.Terracotta
import lt.zodziai.app.ui.theme.TerracottaLight

// ------------------------------------------------------------------
// Pronunciation helpers
// ------------------------------------------------------------------

/** Splits "आश | AHSH" into ("आश", "AHSH"). */
fun splitSay(say: String): Pair<String, String> {
    val parts = say.split("|", limit = 2)
    return if (parts.size == 2) parts[0].trim() to parts[1].trim() else say.trim() to ""
}

/** "dau-GYAU" -> "dau-" normal + "GYAU" highlighted as the stressed syllable. */
fun stressAnnotated(stress: String, normal: Color = Ink, stressed: Color = Terracotta): AnnotatedString =
    buildAnnotatedString {
        val tokens = Regex("[^\\s-]+|[\\s-]+").findAll(stress).map { it.value }
        tokens.forEach { tok ->
            val letters = tok.filter { it.isLetter() }
            val isStressed = letters.isNotEmpty() && letters.all { it.isUpperCase() }
            if (isStressed) {
                withStyle(SpanStyle(color = stressed, fontWeight = FontWeight.ExtraBold)) { append(tok) }
            } else {
                withStyle(SpanStyle(color = normal, fontWeight = FontWeight.Normal)) { append(tok) }
            }
        }
    }

/** Only the pronunciation-key rows whose letters appear in [lt]. */
fun relevantPronKeys(lt: String, keys: List<PronKey>): List<PronKey> {
    val word = lt.lowercase()
    val withoutCh = word.replace("ch", "")
    return keys.filter { key ->
        val label = key.letter.trim()
        if (label.equals("No aspiration", ignoreCase = true)) {
            word.any { it in "ptkbdg" }
        } else {
            label.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.any { v ->
                if (v.length > 1) word.contains(v) else withoutCh.contains(v)
            }
        }
    }
}

/** Big two-line pronunciation: Devanagari large + latin stress line with CAPS highlighted. */
@Composable
fun SayText(say: String, modifier: Modifier = Modifier, large: Boolean = true) {
    val (deva, stress) = splitSay(say)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            deva,
            style = if (large) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
            color = Brown,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (stress.isNotEmpty()) {
            Text(
                stressAnnotated(stress),
                style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                letterSpacing = 1.sp,
            )
        }
    }
}

// ------------------------------------------------------------------
// Header + tabs (back of card and word detail)
// ------------------------------------------------------------------

@Composable
fun SpeakerButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Mint,
            contentColor = BrownDark,
            disabledContainerColor = Sand,
            disabledContentColor = Muted,
        ),
    ) {
        Icon(
            if (enabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = if (enabled) "Play pronunciation" else "Voice not available",
        )
    }
}

@Composable
fun WordHeader(
    word: Word,
    ttsReady: Boolean,
    onSpeak: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                word.lt,
                style = MaterialTheme.typography.displaySmall,
                color = Brown,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            SpeakerButton(enabled = ttsReady, onClick = { onSpeak(word.lt, false) })
        }
        Text(
            word.en,
            style = MaterialTheme.typography.titleLarge,
            color = Ink,
            textAlign = TextAlign.Center,
        )
    }
}

private data class AnswerTab(val title: String, val icon: ImageVector)

private val answerTabs = listOf(
    AnswerTab("Meaning", Icons.Rounded.Translate),
    AnswerTab("Say it", Icons.Rounded.RecordVoiceOver),
    AnswerTab("Anchor", Icons.Rounded.Anchor),
    AnswerTab("Use it", Icons.Rounded.ChatBubble),
    AnswerTab("Vilnius tip", Icons.Rounded.Place),
)

const val ANSWER_TAB_COUNT = 5

/**
 * Swipe left/right anywhere on this element to move to the next/previous answer tab.
 * Horizontal drags only, so vertical scrolling of the card keeps working.
 */
fun Modifier.swipeBetweenTabs(tab: Int, count: Int, onTab: (Int) -> Unit): Modifier = composed {
    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    val currentTab by rememberUpdatedState(tab)
    val currentOnTab by rememberUpdatedState(onTab)
    pointerInput(count) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                when {
                    total <= -threshold && currentTab < count - 1 -> currentOnTab(currentTab + 1)
                    total >= threshold && currentTab > 0 -> currentOnTab(currentTab - 1)
                }
            },
        ) { change, dragAmount ->
            change.consume()
            total += dragAmount
        }
    }
}

/** The five answer tabs with their own state; swiping on the tabs area switches tabs. */
@Composable
fun WordAnswerTabs(
    word: Word,
    pronKeys: List<PronKey>,
    ttsReady: Boolean,
    onSpeak: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable(word.id) { mutableIntStateOf(0) }
    WordAnswerTabs(
        word, pronKeys, ttsReady, onSpeak, tab, { tab = it },
        modifier.swipeBetweenTabs(tab, ANSWER_TAB_COUNT) { tab = it },
    )
}

/** The five answer tabs, state hoisted. Place inside a vertically scrolling container. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordAnswerTabs(
    word: Word,
    pronKeys: List<PronKey>,
    ttsReady: Boolean,
    onSpeak: (String, Boolean) -> Unit,
    tab: Int,
    onTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            contentColor = Brown,
            edgePadding = 0.dp,
            divider = { HorizontalDivider(color = Sand) },
        ) {
            answerTabs.forEachIndexed { i, t ->
                Tab(
                    selected = tab == i,
                    onClick = { onTab(i) },
                    selectedContentColor = Brown,
                    unselectedContentColor = Muted,
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(t.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t.title, maxLines = 1, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium)
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        // Page dots: show where you are and that you can swipe.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(ANSWER_TAB_COUNT) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (i == tab) 18.dp else 7.dp, height = 7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (i == tab) Brown else Mint)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { w -> dir * w / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { w -> -dir * w / 3 } + fadeOut())
            },
            label = "answerTab",
        ) { t ->
            when (t) {
                0 -> MeaningTab(word)
                1 -> SayTab(word, pronKeys, ttsReady, onSpeak)
                2 -> AnchorTab(word)
                3 -> UseTab(word)
                else -> TipTab(word)
            }
        }
    }
}

@Composable
private fun LabeledLine(label: String, value: String, valueStyleBig: Boolean = false, italic: Boolean = false) {
    if (value.isBlank()) return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
        Text(
            value,
            style = if (valueStyleBig) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            color = Ink,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeaningTab(word: Word) {
    Column(Modifier.fillMaxWidth()) {
        LabeledLine("English", word.en, valueStyleBig = true)
        LabeledLine("हिंदी · Hindi", word.hi, valueStyleBig = true)
        LabeledLine("ਪੰਜਾਬੀ · Punjabi", word.pa, valueStyleBig = true)
        LabeledLine("Example", "“${word.exampleEn}”", italic = true)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TypeTag(word.type)
            PriorityBadge(word.priority)
        }
    }
}

@Composable
private fun SayTab(word: Word, pronKeys: List<PronKey>, ttsReady: Boolean, onSpeak: (String, Boolean) -> Unit) {
    val keys = relevantPronKeys(word.lt, pronKeys)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MintLight)
                .padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SayText(word.say)
            Spacer(Modifier.height(4.dp))
            Text("Coloured syllable = stress", style = MaterialTheme.typography.labelSmall, color = Muted)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = { onSpeak(word.lt, false) },
                enabled = ttsReady,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Mint, contentColor = BrownDark),
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Play")
            }
            FilledTonalButton(
                onClick = { onSpeak(word.lt, true) },
                enabled = ttsReady,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Sand, contentColor = BrownDark),
            ) {
                Icon(Icons.Rounded.SlowMotionVideo, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Slow")
            }
        }
        if (!ttsReady) {
            Spacer(Modifier.height(6.dp))
            Text(
                "No Lithuanian voice on this phone — the Devanagari guide above is your friend.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                textAlign = TextAlign.Center,
            )
        }
        if (keys.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Sounds in this word",
                style = MaterialTheme.typography.titleSmall,
                color = BrownDark,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            keys.forEach { k ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        k.letter,
                        modifier = Modifier
                            .widthIn(min = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Sand)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = Brown,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        k.devanagari,
                        style = MaterialTheme.typography.titleMedium,
                        color = Brown,
                        modifier = Modifier.widthIn(min = 36.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(k.sounds, style = MaterialTheme.typography.bodyMedium, color = Ink, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AnchorTab(word: Word) {
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Mint)
                .padding(18.dp)
        ) {
            Text("🧠  Memory anchor", style = MaterialTheme.typography.labelLarge, color = BrownDark)
            Spacer(Modifier.height(6.dp))
            Text(word.anchor, style = MaterialTheme.typography.bodyLarge, color = Ink)
        }
        Spacer(Modifier.height(14.dp))
        if (word.root.isNotBlank()) {
            Tag("🕉 Real family word", AmberLight, BrownDark)
            Spacer(Modifier.height(8.dp))
            Text(word.root, style = MaterialTheme.typography.bodyLarge, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "Lithuanian and Sanskrit are ancient cousins — this one is genuinely related.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        } else {
            Tag("Sound-alike anchor", SkyLight, BrownDark)
            Spacer(Modifier.height(6.dp))
            Text(
                "Not a true relative — just a handy sound hook for your memory.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
    }
}

@Composable
private fun UseTab(word: Word) {
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Sand)
                .padding(18.dp)
        ) {
            Text(word.phraseLt, style = MaterialTheme.typography.titleLarge, color = Brown)
            if (word.phraseEn.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(word.phraseEn, style = MaterialTheme.typography.bodyLarge, color = Muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        LabeledLine("Grammar / base form", word.grammar)
    }
}

@Composable
private fun TipTab(word: Word) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(TerracottaLight.copy(alpha = 0.6f))
            .padding(18.dp),
    ) {
        Icon(Icons.Rounded.Place, contentDescription = null, tint = Terracotta, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("📍 Vilnius tip", style = MaterialTheme.typography.labelLarge, color = BrownDark)
            Spacer(Modifier.height(4.dp))
            Text(word.tip.ifBlank { "No tip for this one — try spotting it on a sign in the Old Town!" }, style = MaterialTheme.typography.bodyLarge, color = Ink)
        }
    }
}

/** Bottom sheet with full word details (used from Stats). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailSheet(
    word: Word,
    mastery: Mastery,
    pronKeys: List<PronKey>,
    ttsReady: Boolean,
    onSpeak: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MasteryDot(mastery)
                Spacer(Modifier.width(6.dp))
                Text(masteryLabel(mastery), style = MaterialTheme.typography.labelMedium, color = Muted)
            }
            Spacer(Modifier.height(8.dp))
            WordHeader(word, ttsReady, onSpeak)
            Spacer(Modifier.height(16.dp))
            WordAnswerTabs(word, pronKeys, ttsReady, onSpeak)
        }
    }
}
