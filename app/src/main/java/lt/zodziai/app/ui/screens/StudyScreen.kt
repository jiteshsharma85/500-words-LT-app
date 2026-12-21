package lt.zodziai.app.ui.screens

import androidx.compose.runtime.mutableIntStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lt.zodziai.app.data.CardReason
import lt.zodziai.app.data.Direction
import lt.zodziai.app.data.PronKey
import lt.zodziai.app.data.Rating
import lt.zodziai.app.data.SessionRequest
import lt.zodziai.app.data.StudyCard
import lt.zodziai.app.data.Word
import lt.zodziai.app.ui.Feedback
import lt.zodziai.app.ui.MainViewModel
import lt.zodziai.app.ui.SessionUiState
import lt.zodziai.app.ui.TtsStatus
import lt.zodziai.app.ui.components.AnimatedProgressBar
import lt.zodziai.app.ui.components.PriorityBadge
import lt.zodziai.app.ui.components.SayText
import lt.zodziai.app.ui.components.SpeakerButton
import lt.zodziai.app.ui.components.Tag
import lt.zodziai.app.ui.components.TypeTag
import lt.zodziai.app.ui.components.WordAnswerTabs
import lt.zodziai.app.ui.components.ANSWER_TAB_COUNT
import lt.zodziai.app.ui.components.swipeBetweenTabs
import lt.zodziai.app.ui.components.WordHeader
import lt.zodziai.app.ui.theme.Amber
import lt.zodziai.app.ui.theme.AmberLight
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sky
import lt.zodziai.app.ui.theme.SkyLight
import lt.zodziai.app.ui.theme.Terracotta
import lt.zodziai.app.ui.theme.TerracottaLight

private const val TTS_MISSING_MESSAGE =
    "Lithuanian voice not installed — install it in Settings › Text-to-speech, or read the Devanagari guide"

@Composable
fun StudyScreen(
    vm: MainViewModel,
    onClose: () -> Unit,
    onFinished: () -> Unit,
) {
    // Keep showing the last state while this screen animates out (the VM clears it on quit).
    val cache = remember { arrayOfNulls<SessionUiState>(1) }
    vm.session?.let { cache[0] = it }
    val ui = cache[0]
    if (ui == null) {
        // e.g. after process death: nothing to show, go back.
        LaunchedEffect(Unit) { onClose() }
        return
    }

    LaunchedEffect(ui.finished) { if (ui.finished) onFinished() }

    var showQuit by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val speaker = vm.speaker
    val ttsStatus = speaker.status
    val ttsReady = ttsStatus == TtsStatus.READY

    BackHandler {
        if (ui.isEmpty || ui.finished) {
            vm.clearSession(); onClose()
        } else {
            showQuit = true
        }
    }

    // One-time friendly warning if the Lithuanian voice is missing.
    LaunchedEffect(ttsStatus) {
        if ((ttsStatus == TtsStatus.MISSING || ttsStatus == TtsStatus.UNAVAILABLE) && !vm.ttsWarningShown) {
            vm.ttsWarningShown = true
            snackbar.showSnackbar(TTS_MISSING_MESSAGE, withDismissAction = true, duration = SnackbarDuration.Long)
        }
    }

    // "Mastered!" toast.
    LaunchedEffect(ui.feedback?.id) {
        val fb = ui.feedback
        if (fb != null && fb.mastered) {
            snackbar.showSnackbar("Mastered! ⭐  ${fb.word}", duration = SnackbarDuration.Short)
        }
    }

    // Auto-play audio on new LT→EN card.
    LaunchedEffect(ui.cardKey, ttsReady) {
        val c = ui.card
        if (c != null && ttsReady && vm.settings.autoPlayAudio && c.direction == Direction.LT_TO_EN && !ui.flipped) {
            speaker.speak(c.word.lt)
        }
    }

    val onSpeak: (String, Boolean) -> Unit = { text, slow -> speaker.speak(text, slow) }

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (!ui.isEmpty) {
                StudyTopBar(
                    completed = ui.completed,
                    total = ui.initialCount,
                    remaining = ui.remaining,
                    onClose = { showQuit = true },
                )
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (ui.isEmpty) {
                EmptySession(
                    vm = vm,
                    onHome = { vm.clearSession(); onClose() },
                    onLearnLesson = { level, lesson -> vm.startSession(SessionRequest.Lesson(level, lesson)) },
                )
            } else {
                StudyContent(ui, vm, ttsReady, onSpeak)
            }
        }
    }

    if (showQuit) {
        AlertDialog(
            onDismissRequest = { showQuit = false },
            title = { Text("Take a break?") },
            text = { Text("Your progress so far is saved. You can pick up the rest any time.") },
            confirmButton = {
                TextButton(onClick = {
                    showQuit = false
                    if (vm.quitSession()) onFinished() else onClose()
                }) { Text("Quit session", color = Terracotta) }
            },
            dismissButton = {
                TextButton(onClick = { showQuit = false }) { Text("Keep going") }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun StudyTopBar(completed: Int, total: Int, remaining: Int, onClose: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 4.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = "Quit session", tint = Brown)
        }
        AnimatedProgressBar(
            progress = if (total > 0) completed.toFloat() / total else 0f,
            modifier = Modifier.weight(1f),
            height = 12.dp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "$remaining left",
            style = MaterialTheme.typography.labelLarge,
            color = Brown,
        )
    }
}

private data class CardFrame(val key: Int, val card: StudyCard?)

@Composable
private fun StudyContent(
    ui: SessionUiState,
    vm: MainViewModel,
    ttsReady: Boolean,
    onSpeak: (String, Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp)
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            AnimatedContent(
                targetState = CardFrame(ui.cardKey, ui.card),
                contentKey = { it.key },
                transitionSpec = {
                    (slideInHorizontally(tween(380)) { it } + fadeIn(tween(380))) togetherWith
                        (slideOutHorizontally(tween(320)) { -it } + fadeOut(tween(320)))
                },
                label = "card",
                modifier = Modifier.fillMaxSize(),
            ) { frame ->
                val card = frame.card
                if (card != null) {
                    val isCurrent = frame.key == ui.cardKey
                    FlipCard(
                        card = card,
                        flipped = if (isCurrent) ui.flipped else true,
                        hintsShown = if (isCurrent) ui.hintsShown else 0,
                        pronKeys = vm.pronunciationKey,
                        ttsReady = ttsReady,
                        onSpeak = onSpeak,
                        onTapFront = { vm.flip() },
                    )
                }
            }
            FloatingXp(
                feedback = ui.feedback,
                alreadyPlayed = (ui.feedback?.id ?: 0) <= vm.lastFeedbackAnimated,
                onPlayed = { vm.lastFeedbackAnimated = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Spacer(Modifier.height(14.dp))
        AnimatedContent(
            targetState = ui.flipped,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "controls",
        ) { flipped ->
            if (!flipped) {
                FrontControls(
                    hintsShown = ui.hintsShown,
                    onHint = { vm.revealHint() },
                    onShow = { vm.flip() },
                )
            } else {
                RatingRow(
                    previews = ui.previews,
                    hintsShown = ui.hintsShown,
                    onRate = { r ->
                        haptic.performHapticFeedback(
                            if (r == Rating.AGAIN) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                        vm.answer(r)
                    },
                )
            }
        }
    }
}

// ------------------------------------------------------------------
// The flip card
// ------------------------------------------------------------------

@Composable
private fun FlipCard(
    card: StudyCard,
    flipped: Boolean,
    hintsShown: Int,
    pronKeys: List<PronKey>,
    ttsReady: Boolean,
    onSpeak: (String, Boolean) -> Unit,
    onTapFront: () -> Unit,
) {
    // Springy flip: a little overshoot and settle, like a real card snapping over.
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 140f),
        label = "flip",
    )
    // 0 at rest, 1 at the half-way point of the flip.
    val lift = kotlin.math.sin(Math.toRadians(rotation.coerceIn(0f, 180f).toDouble())).toFloat()
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
                // The card lifts off the table, grows a touch and tilts while it turns.
                val scale = 1f + 0.07f * lift
                scaleX = scale
                scaleY = scale
                translationY = -28f * density * lift
                rotationZ = (if (flipped) -4f else 4f) * lift
            }
    ) {
        if (rotation <= 90f) {
            CardSurface(onClick = onTapFront) {
                CardFront(card, hintsShown, ttsReady, onSpeak)
            }
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                CardSurface {
                    CardBack(card.word, pronKeys, ttsReady, onSpeak)
                }
            }
        }
    }
}

@Composable
private fun CardSurface(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            content = content,
        )
    } else {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            content = content,
        )
    }
}

private fun reasonLabel(r: CardReason): Pair<String, Color> = when (r) {
    CardReason.NEW -> "✨ New word" to AmberLight
    CardReason.LEARNING -> "🌱 Learning" to MintLight
    CardReason.REVIEW -> "🔁 Review" to SkyLight
    CardReason.TRICKY -> "🎯 Tricky" to TerracottaLight
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardFront(card: StudyCard, hintsShown: Int, ttsReady: Boolean, onSpeak: (String, Boolean) -> Unit) {
    val w = card.word
    val ltToEn = card.direction == Direction.LT_TO_EN
    val hints = remember(card.word.id, card.direction) { hintsFor(card) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minH = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minH)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val (label, bg) = reasonLabel(card.reason)
                Tag(label, bg, BrownDark)
                Spacer(Modifier.weight(1f))
                if (hintsShown > 0) {
                    Tag("💡 $hintsShown hint${if (hintsShown > 1) "s" else ""} used", AmberLight, BrownDark)
                } else {
                    Text(if (ltToEn) "LT → EN" else "EN → LT", style = MaterialTheme.typography.labelMedium, color = Muted)
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (ltToEn) {
                    Text(
                        w.lt,
                        style = MaterialTheme.typography.displayMedium,
                        color = Brown,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    SpeakerButton(enabled = ttsReady, onClick = { onSpeak(w.lt, false) })
                } else {
                    Text(
                        w.en,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Brown,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(w.hi, style = MaterialTheme.typography.titleLarge, color = Ink, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TypeTag(w.type)
                    PriorityBadge(w.priority)
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    if (ltToEn) "What does it mean?" else "Say it in Lithuanian",
                    style = MaterialTheme.typography.titleMedium,
                    color = Muted,
                )
                Spacer(Modifier.height(16.dp))
                hints.forEachIndexed { i, hint ->
                    AnimatedVisibility(
                        visible = i < hintsShown,
                        enter = fadeIn() + expandVertically() + scaleIn(initialScale = 0.9f),
                    ) {
                        HintBubble(index = i + 1, hint = hint)
                    }
                }
            }
            Text(
                "Tap the card or “Show answer” when ready",
                style = MaterialTheme.typography.labelSmall,
                color = Muted.copy(alpha = 0.7f),
            )
        }
    }
}

private sealed class Hint(val label: String) {
    class Plain(label: String, val text: String) : Hint(label)
    class Pronunciation(label: String, val say: String) : Hint(label)
}

private fun hintsFor(card: StudyCard): List<Hint> {
    val w = card.word
    return if (card.direction == Direction.LT_TO_EN) {
        listOf(
            Hint.Pronunciation("Pronunciation", w.say),
            Hint.Plain("In a phrase", w.phraseLt),
            Hint.Plain("Memory anchor", w.anchor),
        )
    } else {
        listOf(
            Hint.Plain("First letter", letterPattern(w.lt)),
            Hint.Plain("In a phrase", blankedPhrase(w)),
            Hint.Pronunciation("Pronunciation", w.say),
        )
    }
}

/** "aš" -> "a _   (2 letters)". */
private fun letterPattern(lt: String): String {
    val trimmed = lt.trim()
    val letters = trimmed.count { it.isLetter() }
    val pattern = trimmed.mapIndexed { i, c ->
        when {
            i == 0 && letters > 1 -> c.toString() // a 1-letter word (o, į) would be fully revealed
            c == ' ' -> "  "
            c.isLetter() -> "_"
            else -> c.toString()
        }
    }.joinToString(" ")
    return "$pattern   ($letters letter${if (letters == 1) "" else "s"})"
}

/** Lithuanian phrase with the target word blanked out; falls back to the English phrase. */
private fun blankedPhrase(w: Word): String {
    val target = w.lt.trim()
    if (target.isEmpty()) return w.phraseEn.ifBlank { w.phraseLt }
    val whole = Regex("(?<!\\p{L})" + Regex.escape(target) + "(?!\\p{L})", RegexOption.IGNORE_CASE)
    if (whole.containsMatchIn(w.phraseLt)) return whole.replace(w.phraseLt, "____")
    val loose = Regex(Regex.escape(target), RegexOption.IGNORE_CASE)
    if (loose.containsMatchIn(w.phraseLt)) return loose.replace(w.phraseLt, "____")
    return w.phraseEn.ifBlank { "____" }
}

@Composable
private fun HintBubble(index: Int, hint: Hint) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AmberLight.copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "💡 Hint $index · ${hint.label}",
            style = MaterialTheme.typography.labelMedium,
            color = BrownDark,
        )
        Spacer(Modifier.height(4.dp))
        when (hint) {
            is Hint.Plain -> Text(
                hint.text,
                style = MaterialTheme.typography.bodyLarge,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            is Hint.Pronunciation -> SayText(hint.say, large = false)
        }
    }
}

@Composable
private fun CardBack(word: Word, pronKeys: List<PronKey>, ttsReady: Boolean, onSpeak: (String, Boolean) -> Unit) {
    var tab by rememberSaveable(word.id) { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxSize()
            // Swipe anywhere on the card back to move between answer tabs.
            .swipeBetweenTabs(tab, ANSWER_TAB_COUNT) { tab = it }
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        WordHeader(word, ttsReady, onSpeak)
        Spacer(Modifier.height(14.dp))
        WordAnswerTabs(word, pronKeys, ttsReady, onSpeak, tab, { tab = it })
    }
}

// ------------------------------------------------------------------
// Controls
// ------------------------------------------------------------------

@Composable
private fun FrontControls(hintsShown: Int, onHint: () -> Unit, onShow: () -> Unit) {
    val maxHints = MainViewModel.MAX_HINTS
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onHint,
            enabled = hintsShown < maxHints,
            modifier = Modifier.heightIn(min = 60.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = if (hintsShown < maxHints) Amber else Muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hint", color = Brown)
                }
                Text(
                    if (hintsShown < maxHints) "Hint ${hintsShown + 1}/$maxHints" else "No more",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                )
            }
        }
        Button(
            onClick = onShow,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brown, contentColor = Color.White),
        ) {
            Text("Show answer", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private data class RatingStyle(val rating: Rating, val label: String, val bg: Color, val fg: Color)

private val ratingStyles = listOf(
    RatingStyle(Rating.AGAIN, "Again", Terracotta, Color.White),
    RatingStyle(Rating.HARD, "Hard", Sky, BrownDark),
    RatingStyle(Rating.GOOD, "Good", MintDeep, BrownDark),
    RatingStyle(Rating.EASY, "Easy", Brown, Color.White),
)

@Composable
private fun RatingRow(previews: Map<Rating, String>, hintsShown: Int, onRate: (Rating) -> Unit) {
    val leanHard = hintsShown >= 2
    Column(Modifier.fillMaxWidth()) {
        if (leanHard) {
            Text(
                "You used $hintsShown hints — “Hard” keeps your schedule honest 😉",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ratingStyles.forEach { s ->
                val dim = leanHard && s.rating == Rating.EASY
                val highlight = leanHard && s.rating == Rating.HARD
                Button(
                    onClick = { onRate(s.rating) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .alpha(if (dim) 0.4f else 1f),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = s.bg, contentColor = s.fg),
                    border = if (highlight) BorderStroke(2.dp, Brown) else null,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            previews[s.rating] ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingXp(
    feedback: Feedback?,
    alreadyPlayed: Boolean,
    onPlayed: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (feedback == null || alreadyPlayed) return
    key(feedback.id) {
        val anim = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            anim.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
            onPlayed(feedback.id)
        }
        val t = anim.value
        if (t < 1f) {
            Surface(
                modifier = modifier
                    .padding(bottom = 24.dp)
                    .graphicsLayer {
                        translationY = -140f * density * t
                        alpha = if (t < 0.15f) t / 0.15f else 1f - ((t - 0.15f) / 0.85f)
                        val s = 0.8f + 0.3f * minOf(1f, t * 4f)
                        scaleX = s
                        scaleY = s
                    },
                shape = CircleShape,
                color = if (feedback.correct) Mint else TerracottaLight,
                shadowElevation = 4.dp,
            ) {
                Text(
                    buildString {
                        append(if (feedback.xp > 0) "+${feedback.xp} XP" else if (feedback.correct) "Nice!" else "We'll retry it")
                        if (feedback.nextDue.isNotBlank()) append(" · next ${feedback.nextDue}")
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrownDark,
                )
            }
        }
    }
}

// ------------------------------------------------------------------
// Empty state
// ------------------------------------------------------------------

@Composable
private fun EmptySession(
    vm: MainViewModel,
    onHome: () -> Unit,
    onLearnLesson: (Int, Int) -> Unit,
) {
    val next = vm.dashboard.nextLesson
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(Mint),
            contentAlignment = Alignment.Center,
        ) {
            Text("🌿", style = MaterialTheme.typography.displayMedium)
        }
        Spacer(Modifier.height(24.dp))
        Text("All caught up!", style = MaterialTheme.typography.headlineMedium, color = Brown)
        Spacer(Modifier.height(8.dp))
        Text(
            "Nothing is due right now. Come back later — your brain is busy filing away what you learned.",
            style = MaterialTheme.typography.bodyLarge,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        if (next != null) {
            Button(
                onClick = { onLearnLesson(next.level, next.lesson) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brown),
            ) {
                Text("Learn Level ${next.level} · Lesson ${next.lesson}", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
        }
        OutlinedButton(
            onClick = onHome,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text("Back home", color = Brown)
        }
    }
}
