package lt.zodziai.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lt.zodziai.app.data.LessonInfo
import lt.zodziai.app.data.LessonStatus
import lt.zodziai.app.data.LevelInfo
import lt.zodziai.app.ui.MainViewModel
import lt.zodziai.app.ui.components.AnimatedProgressBar
import lt.zodziai.app.ui.components.MasteryDot
import lt.zodziai.app.ui.components.SoftCard
import lt.zodziai.app.ui.components.masteryLabel
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import lt.zodziai.app.ui.theme.SandDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelsScreen(
    vm: MainViewModel,
    onStudyLesson: (Int, Int) -> Unit,
) {
    val levels = vm.levels
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val currentLevel = levels.firstOrNull { it.unlocked && !it.completed }?.level
        ?: levels.lastOrNull { it.unlocked }?.level ?: 1
    var expanded by rememberSaveable { mutableIntStateOf(currentLevel) }
    var sheetLevel by rememberSaveable { mutableIntStateOf(0) }
    var sheetLesson by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        val idx = levels.indexOfFirst { it.level == currentLevel }
        if (idx > 1) listState.scrollToItem(idx) // +1 header item, keep one card of context above
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 16.dp, bottom = 28.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 16.dp)) {
                Text("Your path", style = MaterialTheme.typography.headlineLarge, color = Brown)
                Text(
                    "${levels.size} levels · ${vm.totalWords} words · 5 words per lesson",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
            }
        }
        itemsIndexed(levels, key = { _, l -> l.level }) { index, level ->
            LevelRow(
                level = level,
                isFirst = index == 0,
                isLast = index == levels.lastIndex,
                expanded = expanded == level.level,
                onToggle = { if (level.unlocked) expanded = if (expanded == level.level) 0 else level.level },
                onLesson = { lesson ->
                    if (lesson.status != LessonStatus.LOCKED) {
                        sheetLevel = lesson.level
                        sheetLesson = lesson.lesson
                    }
                },
            )
        }
    }

    val selected = if (sheetLevel > 0) vm.findLesson(sheetLevel, sheetLesson) else null
    if (selected != null) {
        LessonSheet(
            lesson = selected,
            vm = vm,
            onDismiss = { sheetLevel = 0; sheetLesson = 0 },
            onStudy = {
                val l = selected
                sheetLevel = 0; sheetLesson = 0
                onStudyLesson(l.level, l.lesson)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelRow(
    level: LevelInfo,
    isFirst: Boolean,
    isLast: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLesson: (LessonInfo) -> Unit,
) {
    val nodeSize = 48.dp
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                // Dashed path line connecting the level nodes.
                val x = nodeSize.toPx() / 2
                val nodeCenterY = 20.dp.toPx() + nodeSize.toPx() / 2
                val startY = if (isFirst) nodeCenterY else 0f
                val endY = if (isLast) nodeCenterY else size.height
                drawLine(
                    color = if (level.completed) MintDeep else SandDark,
                    start = Offset(x, startY),
                    end = Offset(x, endY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (level.completed) null else PathEffect.dashPathEffect(floatArrayOf(14f, 14f)),
                )
            }
    ) {
        Box(
            Modifier
                .padding(top = 20.dp)
                .size(nodeSize)
                .clip(CircleShape)
                .background(
                    when {
                        level.completed -> Brown
                        level.unlocked -> Mint
                        else -> Sand
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                level.completed -> Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = Color.White)
                level.unlocked -> Text("${level.level}", style = MaterialTheme.typography.titleMedium, color = BrownDark)
                else -> Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = Muted, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        SoftCard(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
                .graphicsLayer { alpha = if (level.unlocked) 1f else 0.6f },
            color = if (level.unlocked) Color.White else Sand,
            contentPadding = 0.dp,
        ) {
            Column(
                Modifier
                    .clickable(enabled = level.unlocked, onClick = onToggle)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(level.title, style = MaterialTheme.typography.titleMedium, color = BrownDark)
                        Text(
                            level.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                            maxLines = if (expanded) 3 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (level.unlocked) {
                        val rot by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
                        Icon(
                            Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = Brown,
                            modifier = Modifier.graphicsLayer { rotationZ = rot },
                        )
                    } else {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (level.unlocked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedProgressBar(
                            progress = level.masteryPercent / 100f,
                            modifier = Modifier.weight(1f),
                            height = 8.dp,
                            color = if (level.completed) Brown else MintDeep,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("${level.masteryPercent}%", style = MaterialTheme.typography.labelMedium, color = Brown)
                    }
                } else {
                    Text(
                        "Finish Level ${level.level - 1} to unlock",
                        style = MaterialTheme.typography.labelMedium,
                        color = Muted,
                    )
                }
                AnimatedVisibility(
                    visible = expanded && level.unlocked,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    FlowRow(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        level.lessons.forEach { lesson ->
                            LessonNode(lesson, onClick = { onLesson(lesson) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonNode(lesson: LessonInfo, onClick: () -> Unit) {
    val size = 52.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(60.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size + 8.dp)) {
            if (lesson.status == LessonStatus.AVAILABLE) {
                val inf = rememberInfiniteTransition(label = "lessonPulse")
                val pulse by inf.animateFloat(
                    initialValue = 0f, targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
                    label = "pulse",
                )
                Box(
                    Modifier
                        .size(size)
                        .graphicsLayer {
                            scaleX = 1f + 0.3f * pulse
                            scaleY = 1f + 0.3f * pulse
                            alpha = 0.6f * (1f - pulse)
                        }
                        .clip(CircleShape)
                        .background(MintDeep)
                )
            }
            val clickable = lesson.status != LessonStatus.LOCKED
            Box(
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        when (lesson.status) {
                            LessonStatus.LOCKED -> Sand
                            LessonStatus.AVAILABLE -> Mint
                            LessonStatus.IN_PROGRESS -> Color.White
                            LessonStatus.DONE -> Brown
                        }
                    )
                    .then(
                        if (lesson.status == LessonStatus.IN_PROGRESS) {
                            Modifier.drawBehind {
                                val s = 5.dp.toPx()
                                val arc = Size(this.size.width - s, this.size.height - s)
                                drawArc(MintLight, 0f, 360f, false, topLeft = Offset(s / 2, s / 2), size = arc, style = Stroke(s))
                                drawArc(MintDeep, -90f, 180f, false, topLeft = Offset(s / 2, s / 2), size = arc, style = Stroke(s, cap = StrokeCap.Round))
                            }
                        } else if (lesson.status == LessonStatus.AVAILABLE) {
                            Modifier.border(2.dp, MintDeep, CircleShape)
                        } else Modifier
                    )
                    .clickable(enabled = clickable, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                when (lesson.status) {
                    LessonStatus.LOCKED -> Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = Muted, modifier = Modifier.size(18.dp))
                    LessonStatus.DONE -> Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color.White)
                    else -> Text(
                        "${lesson.lesson}",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrownDark,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
        Text(
            when (lesson.status) {
                LessonStatus.DONE -> "${lesson.masteryPercent}%"
                LessonStatus.LOCKED -> "Lesson ${lesson.lesson}"
                LessonStatus.AVAILABLE -> "Start"
                LessonStatus.IN_PROGRESS -> "Lesson ${lesson.lesson}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (lesson.status == LessonStatus.AVAILABLE) MintDeep else Muted,
            fontWeight = if (lesson.status == LessonStatus.AVAILABLE) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonSheet(
    lesson: LessonInfo,
    vm: MainViewModel,
    onDismiss: () -> Unit,
    onStudy: () -> Unit,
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
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Text("Level ${lesson.level} · Lesson ${lesson.lesson}", style = MaterialTheme.typography.headlineSmall, color = Brown)
            Text(
                when (lesson.status) {
                    LessonStatus.DONE -> "Done · ${lesson.masteryPercent}% mastery — practise again any time"
                    LessonStatus.IN_PROGRESS -> "In progress · ${lesson.masteryPercent}% mastery"
                    else -> "${lesson.words.size} new words waiting for you"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
            Spacer(Modifier.height(16.dp))
            lesson.words.forEachIndexed { i, w ->
                val m = vm.masteryOf(w.id)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MasteryDot(m, size = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(w.lt, style = MaterialTheme.typography.titleMedium, color = BrownDark, modifier = Modifier.width(120.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("—", color = Muted)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(w.en, style = MaterialTheme.typography.bodyMedium, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(masteryLabel(m), style = MaterialTheme.typography.labelSmall, color = Muted)
                    }
                }
                if (i < lesson.words.lastIndex) HorizontalDivider(color = Sand)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onStudy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brown),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Study this lesson", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
