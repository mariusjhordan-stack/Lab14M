package dev.mindfuldays.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.model.MindfulnessAttitude
import dev.mindfuldays.app.data.repository.AppPreferences
import dev.mindfuldays.app.data.repository.AttitudeRepository
import dev.mindfuldays.app.data.repository.MeditationSession
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.data.repository.ReflectionEntry
import dev.mindfuldays.app.data.repository.startOfDayMillis
import dev.mindfuldays.app.ui.theme.MindfulDaysTheme
import dev.mindfuldays.app.ui.viewmodel.MindfulnessUiState
import dev.mindfuldays.app.ui.viewmodel.MindfulnessViewModel
import dev.mindfuldays.app.widget.MindfulWidgetDataStore
import kotlinx.coroutines.launch

private const val INITIAL_REFLECTION = "Embracing the present moment is the starting point of all authentic transformation."

@Composable
fun HomeScreen(
    viewModel: MindfulnessViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToTimer: () -> Unit,
    preferences: AppPreferences = AppPreferences(),
    sessions: List<MeditationSession> = emptyList(),
    onSelectAttitude: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedReflections by MindfulDataRepository.reflectionsFlow(context).collectAsStateWithLifecycle(emptyList())
    val attitudeRepository = remember { AttitudeRepository() }
    val attitude = attitudeRepository.attitudes.getOrNull(preferences.selectedAttitudeId - 1)
        ?: uiState.attitude
    val attitudeTitle = if (attitude.nameRes != 0) stringResource(attitude.nameRes) else attitude.name
    val attitudeDescription = if (attitude.descriptionRes != 0) stringResource(attitude.descriptionRes) else attitude.description
    val savedReflection = savedReflections.firstOrNull()
    val displayReflection = if (uiState.aiReflection == INITIAL_REFLECTION && savedReflection != null) savedReflection.reflection else uiState.aiReflection
    val displayPractice = uiState.recommendation.ifBlank { savedReflection?.recommendation.orEmpty() }
    val displayWord = uiState.word.ifBlank { savedReflection?.word.orEmpty() }
    val displayMeaning = uiState.wordMeaning.ifBlank { savedReflection?.meaning.orEmpty() }
    val previousPackage = remember { mutableStateOf(listOf(uiState.aiReflection, uiState.recommendation, uiState.word, uiState.wordMeaning)) }

    LaunchedEffect(attitude.id, uiState.aiReflection, uiState.recommendation, uiState.word, uiState.wordMeaning) {
        val packageValues = listOf(uiState.aiReflection, uiState.recommendation, uiState.word, uiState.wordMeaning)
        val isNewReflection = previousPackage.value != packageValues
        previousPackage.value = packageValues
        MindfulWidgetDataStore.saveAttitude(
            context = context,
            title = attitudeTitle,
            number = attitude.id,
            reflection = displayReflection,
            isNewReflection = isNewReflection
        )
        if (isNewReflection) {
            MindfulDataRepository.saveReflection(
                context,
                ReflectionEntry(
                    createdAt = System.currentTimeMillis(),
                    attitude = attitudeTitle,
                    reflection = uiState.aiReflection,
                    recommendation = uiState.recommendation,
                    word = uiState.word,
                    meaning = uiState.wordMeaning
                )
            )
        }
    }

    val attitudePractice = stringResource(attitudePracticeRes(attitude.id))
    val streak = currentStreak(sessions)
    val minutesToday = sessions.filter { it.completedAt >= startOfDayMillis(System.currentTimeMillis()) }.sumOf { it.durationMinutes }
    var showAttitudePicker by remember { mutableStateOf(false) }
    var showAttitudeDetails by remember { mutableStateOf(false) }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(48.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.app_title_caps), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.subtitle_attitude_progress, attitude.id), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onNavigateToSettings) {
                    Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ElevatedCard(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_streak, streak), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary)
                }
                ElevatedCard(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_minutes_today, minutesToday), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary)
                }
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showAttitudePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.home_choose_attitude))
                    }
                    Text(attitudeTitle, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                    Text(attitudeDescription, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = { showAttitudeDetails = true }) { Text(stringResource(R.string.home_attitude_detail)) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(displayReflection.ifBlank { stringResource(R.string.home_no_reflection) }, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (displayPractice.isNotBlank()) {
                        Text(stringResource(R.string.home_practice), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(displayPractice, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (displayWord.isNotBlank()) {
                        Text(stringResource(R.string.home_word_of_day), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.history_word, displayWord, displayMeaning))
                    }
                    if (uiState.isOfflineFallback) Text(stringResource(R.string.reflection_offline_notice), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    Button(
                        onClick = { viewModel.generateAiReflection(attitudeTitle = attitudeTitle, languageCode = "en") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoadingAi
                    ) {
                        if (uiState.isLoadingAi) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ai_reflection_button))
                    }
                }
            }

            Button(onClick = onNavigateToTimer, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.home_start_meditation), fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showAttitudePicker) {
        AlertDialog(
            onDismissRequest = { showAttitudePicker = false },
            title = { Text(stringResource(R.string.home_choose_attitude)) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    TextButton(onClick = { onSelectAttitude(0); showAttitudePicker = false }) { Text(stringResource(R.string.home_today_default)) }
                    attitudeRepository.attitudes.forEach { item ->
                        TextButton(onClick = { onSelectAttitude(item.id); showAttitudePicker = false }) {
                            Text(stringResource(item.nameRes))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAttitudePicker = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
    if (showAttitudeDetails) {
        AlertDialog(
            onDismissRequest = { showAttitudeDetails = false },
            title = { Text(attitudeTitle) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(attitudeDescription)
                Text(stringResource(R.string.home_practice))
                Text(attitudePractice)
            } },
            confirmButton = { TextButton(onClick = { showAttitudeDetails = false }) { Text(stringResource(R.string.action_done)) } }
        )
    }
}

@Composable
fun HomeScreenContent(
    attitude: MindfulnessAttitude,
    aiReflection: String,
    isLoadingAi: Boolean,
    onGenerateAiReflection: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.app_title_caps), color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = onNavigateToSettings) { Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title)) }
            }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(if (attitude.nameRes != 0) stringResource(attitude.nameRes) else attitude.name, style = MaterialTheme.typography.headlineMedium)
                    Text(if (attitude.descriptionRes != 0) stringResource(attitude.descriptionRes) else attitude.description)
                    HorizontalDivider()
                    Text(aiReflection, fontStyle = FontStyle.Italic)
                    Button(onClick = onGenerateAiReflection, enabled = !isLoadingAi, modifier = Modifier.fillMaxWidth()) {
                        if (isLoadingAi) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.btn_new_reflection))
                    }
                }
            }
            OutlinedButton(onClick = onNavigateToTimer, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.btn_start_timer), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun attitudePracticeRes(id: Int): Int = when (id) {
    1 -> R.string.attitude_1_practice
    2 -> R.string.attitude_2_practice
    3 -> R.string.attitude_3_practice
    4 -> R.string.attitude_4_practice
    5 -> R.string.attitude_5_practice
    6 -> R.string.attitude_6_practice
    7 -> R.string.attitude_7_practice
    8 -> R.string.attitude_8_practice
    else -> R.string.attitude_9_practice
}

private fun currentStreak(sessions: List<MeditationSession>): Int {
    val days = sessions.map { startOfDayMillis(it.completedAt) }.toSet()
    var cursor = startOfDayMillis(System.currentTimeMillis())
    if (cursor !in days) cursor -= 86_400_000L
    var result = 0
    while (cursor in days) { result++; cursor -= 86_400_000L }
    return result
}
