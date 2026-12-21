package lt.zodziai.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import lt.zodziai.app.data.Settings
import lt.zodziai.app.ui.MainViewModel
import lt.zodziai.app.ui.components.SectionTitle
import lt.zodziai.app.ui.components.SoftCard
import lt.zodziai.app.ui.theme.Brown
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Ink
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.MintDeep
import lt.zodziai.app.ui.theme.MintLight
import lt.zodziai.app.ui.theme.Muted
import lt.zodziai.app.ui.theme.Sand
import lt.zodziai.app.ui.theme.Terracotta
import kotlin.math.roundToInt
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

private const val MIN_GOAL = 5
private const val MAX_GOAL = 25

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val settings = vm.settings
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showReset by rememberSaveable { mutableStateOf(false) }
    val update: (Settings) -> Unit = { vm.updateSettings(it) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineLarge, color = Brown)
                Text("Make Žodžiai fit your day.", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
        }
        item { DailyGoalCard(settings, update) }
        item {
            SoftCard(Modifier.fillMaxWidth(), contentPadding = 8.dp) {
                SwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Daily reminder",
                    subtitle = "A gentle nudge if you haven't studied yet",
                    checked = settings.remindersOn,
                    onChange = { update(settings.copy(remindersOn = it)) },
                )
                HorizontalDivider(color = Sand, modifier = Modifier.padding(horizontal = 12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = settings.remindersOn) { showTimePicker = true }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(Icons.Rounded.Schedule)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Reminder time", style = MaterialTheme.typography.titleSmall, color = if (settings.remindersOn) BrownDark else Muted)
                        Text("Tap to change", style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    Text(
                        formatTime(settings.reminderHour, settings.reminderMinute),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (settings.remindersOn) Brown else Muted,
                    )
                }
            }
        }
        item {
            SoftCard(Modifier.fillMaxWidth(), contentPadding = 8.dp) {
                SwitchRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = "Reverse cards",
                    subtitle = "Also quiz me English → Lithuanian",
                    checked = settings.reverseCards,
                    onChange = { update(settings.copy(reverseCards = it)) },
                )
                HorizontalDivider(color = Sand, modifier = Modifier.padding(horizontal = 12.dp))
                SwitchRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = "Auto-play audio",
                    subtitle = "Speak each Lithuanian word when it appears",
                    checked = settings.autoPlayAudio,
                    onChange = { update(settings.copy(autoPlayAudio = it)) },
                )
            }
        }
        item { HowItWorksCard() }
        item { SupportCard() }
        item {
            OutlinedButton(
                onClick = { showReset = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Terracotta),
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset progress")
            }
        }
        item {
            Text(
                "Žodžiai · ${vm.totalWords} words · Ačiū, kad mokaisi! (Thanks for learning!)",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                showTimePicker = false
                update(settings.copy(reminderHour = h, reminderMinute = m))
            },
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Reset all progress?") },
            text = {
                Text("This erases every review, your streak and XP. Your settings stay. This can't be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showReset = false
                    vm.resetProgress()
                }) { Text("Reset", color = Terracotta, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Cancel") } },
            containerColor = Color.White,
        )
    }
}

private fun formatTime(h: Int, m: Int) = "%02d:%02d".format(h, m)

@Composable
private fun DailyGoalCard(settings: Settings, update: (Settings) -> Unit) {
    var sliderValue by remember(settings.dailyNewGoal) {
        mutableFloatStateOf(settings.dailyNewGoal.coerceIn(MIN_GOAL, MAX_GOAL).toFloat())
    }
    val goal = sliderValue.roundToInt()
    SoftCard(Modifier.fillMaxWidth()) {
        SectionTitle("Daily new words", emoji = "🎯")
        Spacer(Modifier.height(4.dp))
        Text(
            "Reviews are always included. This sets how many brand-new words you meet each day.",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { if (goal > MIN_GOAL) update(settings.copy(dailyNewGoal = goal - 1)) },
                enabled = goal > MIN_GOAL,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MintLight, contentColor = BrownDark),
            ) { Icon(Icons.Rounded.Remove, contentDescription = "Fewer") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$goal", style = MaterialTheme.typography.displaySmall, color = Brown, fontWeight = FontWeight.ExtraBold)
                Text(
                    when {
                        goal <= 5 -> "Relaxed · ~5 min a day"
                        goal <= 10 -> "Steady · ~10 min a day"
                        goal <= 15 -> "Keen · ~15 min a day"
                        else -> "Intense · 20+ min a day"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Muted,
                )
            }
            FilledTonalIconButton(
                onClick = { if (goal < MAX_GOAL) update(settings.copy(dailyNewGoal = goal + 1)) },
                enabled = goal < MAX_GOAL,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MintLight, contentColor = BrownDark),
            ) { Icon(Icons.Rounded.Add, contentDescription = "More") }
        }
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = {
                val v = sliderValue.roundToInt().coerceIn(MIN_GOAL, MAX_GOAL)
                if (v != settings.dailyNewGoal) update(settings.copy(dailyNewGoal = v))
            },
            valueRange = MIN_GOAL.toFloat()..MAX_GOAL.toFloat(),
            steps = MAX_GOAL - MIN_GOAL - 1,
            colors = SliderDefaults.colors(
                thumbColor = Brown,
                activeTrackColor = MintDeep,
                inactiveTrackColor = MintLight,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MintLight),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Brown, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = BrownDark)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MintDeep,
                checkedBorderColor = MintDeep,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = Sand,
            ),
        )
    }
}

@Composable
private fun HowItWorksCard() {
    SoftCard(Modifier.fillMaxWidth(), color = Mint) {
        SectionTitle("How it works", emoji = "🧠")
        Spacer(Modifier.height(10.dp))
        HowItem("1", "Active recall", "Try to remember before you flip. The effort of pulling a word out of memory is what makes it stick — hints are fine, but try first!")
        HowItem("2", "Spaced repetition", "Each word comes back just before you'd forget it: minutes, then days, then weeks. Words you find easy fade into the background; tricky ones return more often.")
        HowItem("3", "Rate honestly", "Again = forgot · Hard = got it with effort · Good = remembered · Easy = instant. Honest ratings give you the shortest study time.")
        HowItem("4", "5 words a day", "Small daily lessons beat long weekend sessions. Keep your streak and in about 100 days you'll know the 491 most useful Lithuanian words.")
    }
}

@Composable
private fun HowItem(n: String, title: String, body: String) {
    Row(Modifier.padding(vertical = 6.dp)) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Text(n, style = MaterialTheme.typography.labelLarge, color = Brown)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = BrownDark)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Ink)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    hour: Int,
    minute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(28.dp), color = Color.White, modifier = Modifier.padding(16.dp)) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Remind me at",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrownDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                )
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MintLight,
                        selectorColor = Brown,
                        timeSelectorSelectedContainerColor = Mint,
                        timeSelectorSelectedContentColor = BrownDark,
                        timeSelectorUnselectedContainerColor = Sand,
                        timeSelectorUnselectedContentColor = BrownDark,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                        Text("Set", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private const val COFFEE_URL = "https://www.buymeacoffee.com/jitesh.sharma"
private val CoffeeGreen = Color(0xFF5CC19B)
private val CoffeeCup = Color(0xFFFFDD00)

/** "Buy me a coffee" support button, styled like the official widget (green, black outline, yellow cup). */
@Composable
private fun SupportCard() {
    val context = LocalContext.current
    val wobble = rememberInfiniteTransition(label = "coffee")
    val tilt by wobble.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cupTilt",
    )
    SoftCard(Modifier.fillMaxWidth()) {
        Text("Enjoying Žodžiai?", style = MaterialTheme.typography.titleMedium, color = Brown, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Žodžiai is free and open source. If it helps you learn, you can support it with a coffee.",
            style = MaterialTheme.typography.bodyMedium, color = Muted,
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(COFFEE_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: ActivityNotFoundException) { /* no browser installed */ }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, Color.Black),
            colors = ButtonDefaults.buttonColors(containerColor = CoffeeGreen, contentColor = Color.Black),
        ) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(CoffeeCup),
                contentAlignment = Alignment.Center,
            ) {
                Text("☕", fontSize = 17.sp, modifier = Modifier.graphicsLayer { rotationZ = tilt })
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "Buy me a coffee",
                fontFamily = FontFamily.Cursive,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
