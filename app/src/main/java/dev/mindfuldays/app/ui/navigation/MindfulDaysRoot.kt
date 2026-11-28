package dev.mindfuldays.app.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.data.repository.MeditationSession
import dev.mindfuldays.app.ui.history.HistoryScreen
import dev.mindfuldays.app.ui.home.HomeScreen
import dev.mindfuldays.app.ui.settings.SettingsScreen
import dev.mindfuldays.app.ui.timer.TimerScreen
import dev.mindfuldays.app.ui.viewmodel.MindfulnessViewModel
import dev.mindfuldays.app.timer.TimerController
import kotlinx.coroutines.launch

@Composable
fun MindfulDaysRoot(
    destination: String,
    onDestinationChanged: (String) -> Unit,
    viewModel: MindfulnessViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences by MindfulDataRepository.preferencesFlow(context).collectAsStateWithLifecycle(
        initialValue = dev.mindfuldays.app.data.repository.AppPreferences()
    )
    val sessions by MindfulDataRepository.sessionsFlow(context).collectAsStateWithLifecycle(emptyList())
    var feedbackSession by remember { mutableStateOf<MeditationSession?>(null) }
    var introStep by remember { mutableIntStateOf(-1) }
    val onboardingComplete by MindfulDataRepository.onboardingFlow(context).collectAsStateWithLifecycle(false)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(destination) {
        if (destination == "timer_start") {
            TimerController.startDefault(context)
            onDestinationChanged("timer")
        }
    }
    LaunchedEffect(sessions.firstOrNull()?.id, sessions.firstOrNull()?.feeling) {
        feedbackSession = sessions.firstOrNull { it.feeling == null }
    }
    LaunchedEffect(onboardingComplete) {
        if (!onboardingComplete && introStep == -1) introStep = 0
    }
    LaunchedEffect(Unit) {
        val permissionPrefs = context.getSharedPreferences("notification_permission", android.content.Context.MODE_PRIVATE)
        if (!permissionPrefs.getBoolean("asked", false) && Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            permissionPrefs.edit().putBoolean("asked", true).apply()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val current = if (destination == "timer_start") "timer" else destination
                val items = listOf(
                    Triple("home", R.string.nav_home, Icons.Default.Home),
                    Triple("timer", R.string.nav_meditate, Icons.Default.PlayArrow),
                    Triple("history", R.string.nav_history, Icons.Default.DateRange),
                    Triple("settings", R.string.nav_settings, Icons.Default.Settings)
                )
                items.forEach { (route, title, icon) ->
                    NavigationBarItem(
                        selected = current == route,
                        onClick = { onDestinationChanged(route) },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(stringResource(title)) }
                    )
                }
            }
        }
    ) { insets ->
        when (destination) {
            "timer", "timer_start" -> {
                val timer by MindfulDataRepository.timerFlow(context).collectAsStateWithLifecycle(
                    initialValue = dev.mindfuldays.app.data.repository.TimerState()
                )
                TimerScreen(
                    onNavigateBack = { onDestinationChanged("home") },
                    timerState = timer,
                    onDurationSelected = { minutes -> scope.launch { MindfulDataRepository.setDuration(context, minutes) } },
                    onStart = {
                        scope.launch {
                            if (timer.status == dev.mindfuldays.app.data.repository.TimerStatus.PAUSED) TimerController.resume(context)
                            else TimerController.start(context)
                        }
                    },
                    onPause = { scope.launch { TimerController.pause(context) } },
                    onReset = { scope.launch { TimerController.reset(context) } },
                    modifier = Modifier.padding(insets)
                )
            }
            "history" -> HistoryScreen(Modifier.padding(insets))
            "settings" -> SettingsScreen(
                onNavigateBack = { onDestinationChanged("home") },
                preferences = preferences,
                onPreferencesChange = { updated ->
                    scope.launch {
                        MindfulDataRepository.savePreferences(context, updated)
                        dev.mindfuldays.app.notifications.ReminderScheduler.scheduleAll(context, updated)
                    }
                },
                modifier = Modifier.padding(insets)
            )
            else -> HomeScreen(
                viewModel = viewModel,
                onNavigateToSettings = { onDestinationChanged("settings") },
                onNavigateToTimer = { onDestinationChanged("timer") },
                preferences = preferences,
                sessions = sessions,
                onSelectAttitude = { id ->
                    scope.launch { MindfulDataRepository.savePreferences(context, preferences.copy(selectedAttitudeId = id)) }
                },
                modifier = Modifier.padding(insets)
            )
        }
    }

    if (introStep in 0..2) {
        val titleRes = listOf(R.string.onboarding_title_one, R.string.onboarding_title_two, R.string.onboarding_title_three)[introStep]
        val bodyRes = listOf(R.string.onboarding_body_one, R.string.onboarding_body_two, R.string.onboarding_body_three)[introStep]
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(titleRes)) },
            text = { Text(stringResource(bodyRes)) },
            confirmButton = {
                TextButton(onClick = {
                    if (introStep < 2) introStep++ else {
                        introStep = -1
                        scope.launch { MindfulDataRepository.setOnboardingComplete(context) }
                    }
                }) {
                    Text(stringResource(if (introStep < 2) R.string.onboarding_next else R.string.onboarding_done))
                }
            }
        )
    }

    feedbackSession?.let { session ->
        var feeling by remember(session.id) { mutableIntStateOf(0) }
        var note by remember(session.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.feedback_title)) },
            text = {
                androidx.compose.foundation.layout.Column {
                    Row {
                        (1..5).forEach { rating ->
                            TextButton(onClick = { feeling = rating }) {
                                Text(stringResource(feelingEmojiRes(rating)))
                            }
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(stringResource(R.string.feedback_note_hint)) })
                }
            },
            confirmButton = {
                TextButton(enabled = feeling > 0, onClick = {
                    scope.launch { MindfulDataRepository.saveFeeling(context, session.id, feeling, note) }
                    feedbackSession = null
                }) { Text(stringResource(R.string.feedback_save)) }
            }
        )
    }
}

private fun feelingEmojiRes(rating: Int): Int = when (rating) {
    1 -> R.string.feedback_emoji_one
    2 -> R.string.feedback_emoji_two
    3 -> R.string.feedback_emoji_three
    4 -> R.string.feedback_emoji_four
    else -> R.string.feedback_emoji_five
}
