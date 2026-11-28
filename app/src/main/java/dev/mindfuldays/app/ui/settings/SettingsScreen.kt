package dev.mindfuldays.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.AppPreferences

private enum class ReminderType { ATTITUDE, MEDITATION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    preferences: AppPreferences = AppPreferences(),
    onPreferencesChange: (AppPreferences) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedReminder by remember { mutableStateOf<ReminderType?>(null) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SettingsSection(title = stringResource(R.string.settings_timer_section)) {
                Text(stringResource(R.string.settings_default_duration), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { minutes ->
                        FilterChip(
                            selected = preferences.defaultDurationMinutes == minutes,
                            onClick = { onPreferencesChange(preferences.copy(defaultDurationMinutes = minutes)) },
                            label = { Text(stringResource(R.string.timer_duration_minutes, minutes)) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_sound), modifier = Modifier.weight(1f))
                    Switch(preferences.soundEnabled, { onPreferencesChange(preferences.copy(soundEnabled = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_vibration), modifier = Modifier.weight(1f))
                    Switch(preferences.vibrationEnabled, { onPreferencesChange(preferences.copy(vibrationEnabled = it)) })
                }
            }

            SettingsSection(title = stringResource(R.string.section_daily_reminders)) {
                ReminderRow(
                    title = stringResource(R.string.reminder_daily_attitude),
                    enabled = preferences.attitudeReminderEnabled,
                    time = formatTime(preferences.attitudeReminderHour, preferences.attitudeReminderMinute),
                    onToggle = { onPreferencesChange(preferences.copy(attitudeReminderEnabled = it)) },
                    onTime = { selectedReminder = ReminderType.ATTITUDE }
                )
                HorizontalDivider()
                ReminderRow(
                    title = stringResource(R.string.reminder_meditation),
                    enabled = preferences.meditationReminderEnabled,
                    time = formatTime(preferences.meditationReminderHour, preferences.meditationReminderMinute),
                    onToggle = { onPreferencesChange(preferences.copy(meditationReminderEnabled = it)) },
                    onTime = { selectedReminder = ReminderType.MEDITATION }
                )
            }

            SettingsSection(title = stringResource(R.string.settings_appearance)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_dark_mode), modifier = Modifier.weight(1f))
                    Switch(preferences.darkMode, { onPreferencesChange(preferences.copy(darkMode = it)) })
                }
            }
            SettingsSection(title = stringResource(R.string.section_about)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.about_version_info), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    selectedReminder?.let { type ->
        val hour = if (type == ReminderType.ATTITUDE) preferences.attitudeReminderHour else preferences.meditationReminderHour
        val minute = if (type == ReminderType.ATTITUDE) preferences.attitudeReminderMinute else preferences.meditationReminderMinute
        val pickerState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { selectedReminder = null },
            title = { Text(stringResource(R.string.settings_choose_time)) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = if (type == ReminderType.ATTITUDE) {
                        preferences.copy(attitudeReminderHour = pickerState.hour, attitudeReminderMinute = pickerState.minute)
                    } else preferences.copy(meditationReminderHour = pickerState.hour, meditationReminderMinute = pickerState.minute)
                    onPreferencesChange(updated)
                    selectedReminder = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { selectedReminder = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun ReminderRow(title: String, enabled: Boolean, time: String, onToggle: (Boolean) -> Unit, onTime: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(time, modifier = Modifier.clickable(onClick = onTime), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}

private fun formatTime(hour: Int, minute: Int): String =
    java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).format(java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, hour)
        set(java.util.Calendar.MINUTE, minute)
    }.time)
