package dev.mindfuldays.app.ui.timer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.TimerState
import dev.mindfuldays.app.data.repository.TimerStatus
import dev.mindfuldays.app.ui.theme.MindfulDaysTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    onNavigateBack: () -> Unit,
    timerState: TimerState = TimerState(status = TimerStatus.PAUSED),
    onDurationSelected: ((Int) -> Unit)? = null,
    onStart: (() -> Unit)? = null,
    onPause: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    startImmediately: Boolean = false,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showCustomDuration by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableStateOf("25") }
    val standalone = onStart == null && onPause == null && onReset == null
    var standaloneStatus by remember { mutableStateOf(TimerStatus.PAUSED) }
    var standaloneDuration by remember { mutableIntStateOf(10) }
    var standaloneRemaining by remember { mutableIntStateOf(600) }
    val shownTimerState = if (standalone) TimerState(standaloneDuration, standaloneStatus, remainingSeconds = standaloneRemaining) else timerState
    LaunchedEffect(startImmediately) { if (startImmediately) onStart?.invoke() ?: run { standaloneStatus = TimerStatus.RUNNING } }
    LaunchedEffect(shownTimerState.status, shownTimerState.endTimeMillis) {
        while (shownTimerState.status == TimerStatus.RUNNING) {
            now = System.currentTimeMillis()
            if (standalone) {
                delay(1_000L)
                standaloneRemaining = (standaloneRemaining - 1).coerceAtLeast(0)
                if (standaloneRemaining == 0) standaloneStatus = TimerStatus.FINISHED
            } else {
                delay(1_000L)
            }
        }
    }
    val seconds = when (shownTimerState.status) {
        TimerStatus.RUNNING -> if (standalone) standaloneRemaining else shownTimerState.secondsLeft(now)
        TimerStatus.PAUSED -> shownTimerState.remainingSeconds
        TimerStatus.IDLE -> shownTimerState.durationMinutes * 60
        TimerStatus.FINISHED -> 0
    }
    val timeFormatted = String.format("%02d:%02d", seconds / 60, seconds % 60)
    val totalSeconds = shownTimerState.durationMinutes * 60
    val progress = if (totalSeconds > 0) seconds.toFloat() / totalSeconds else 0f
    val breathTransition = rememberInfiniteTransition(label = "breathing")
    val breathScale by breathTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4_000), RepeatMode.Reverse),
        label = "breathScale"
    )
    val statusText = when (shownTimerState.status) {
        TimerStatus.RUNNING -> stringResource(R.string.status_running)
        TimerStatus.PAUSED -> stringResource(R.string.status_paused)
        TimerStatus.FINISHED -> stringResource(R.string.status_completed)
        TimerStatus.IDLE -> stringResource(R.string.status_ready)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.timer_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.timer_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { minutes ->
                        FilterChip(
                            selected = shownTimerState.durationMinutes == minutes,
                            onClick = {
                                if (shownTimerState.status != TimerStatus.RUNNING) {
                                    if (onDurationSelected != null) onDurationSelected.invoke(minutes)
                                    else { standaloneDuration = minutes; standaloneRemaining = minutes * 60 }
                                }
                            },
                            enabled = shownTimerState.status != TimerStatus.RUNNING,
                            label = { Text(stringResource(R.string.timer_duration_minutes, minutes)) }
                        )
                    }
                }
                TextButton(onClick = { showCustomDuration = true }, enabled = shownTimerState.status != TimerStatus.RUNNING) {
                    Text(stringResource(R.string.timer_custom_duration))
                }
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    strokeWidth = 8.dp,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
                Surface(
                    modifier = Modifier.fillMaxSize(0.65f),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f * breathScale)
                ) {}
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(timeFormatted, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("timer_text"))
                    Spacer(Modifier.height(8.dp))
                    Text(statusText, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("status_text"))
                    if (shownTimerState.status == TimerStatus.RUNNING) {
                        Text(
                            stringResource(if (breathScale > 0.91f) R.string.breath_inhale else R.string.breath_exhale),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedIconButton(
                    onClick = {
                        if (onReset != null) onReset.invoke()
                        else { standaloneStatus = TimerStatus.PAUSED; standaloneRemaining = standaloneDuration * 60 }
                    },
                    modifier = Modifier.size(56.dp).testTag("reset_button"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_reset))
                }
                Button(
                    onClick = {
                        if (shownTimerState.status == TimerStatus.RUNNING) {
                            if (onPause != null) onPause.invoke()
                            else standaloneStatus = TimerStatus.PAUSED
                        } else {
                            if (onStart != null) onStart.invoke()
                            else {
                                if (standaloneStatus == TimerStatus.FINISHED) standaloneRemaining = standaloneDuration * 60
                                standaloneStatus = TimerStatus.RUNNING
                            }
                        }
                    },
                    modifier = Modifier.height(56.dp).testTag("play_pause_button")
                ) {
                    Icon(
                        if (shownTimerState.status == TimerStatus.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (shownTimerState.status == TimerStatus.RUNNING) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (shownTimerState.status == TimerStatus.RUNNING) stringResource(R.string.timer_pause) else stringResource(R.string.timer_start))
                }
            }
        }
    }

    if (showCustomDuration) {
        AlertDialog(
            onDismissRequest = { showCustomDuration = false },
            title = { Text(stringResource(R.string.timer_custom_duration)) },
            text = {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { customMinutes = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.timer_minutes_label)) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    customMinutes.toIntOrNull()?.takeIf { it in 1..180 }?.let { minutes ->
                        if (onDurationSelected != null) onDurationSelected.invoke(minutes)
                        else { standaloneDuration = minutes; standaloneRemaining = minutes * 60 }
                    }
                    showCustomDuration = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDuration = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TimerScreenPreview() {
    MindfulDaysTheme { TimerScreen(onNavigateBack = {}) }
}
