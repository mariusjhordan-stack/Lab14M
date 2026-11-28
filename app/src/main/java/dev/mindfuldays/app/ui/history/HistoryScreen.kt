package dev.mindfuldays.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.MeditationSession
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.data.repository.ReflectionEntry
import dev.mindfuldays.app.data.repository.startOfDayMillis
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions by MindfulDataRepository.sessionsFlow(context).collectAsStateWithLifecycle(emptyList())
    val reflections by MindfulDataRepository.reflectionsFlow(context).collectAsStateWithLifecycle(emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }
    val streak = calculateStreak(sessions)
    val totalMinutes = sessions.sumOf { it.durationMinutes }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryTile(stringResource(R.string.history_total_minutes), "$totalMinutes")
            SummaryTile(stringResource(R.string.history_current_streak), stringResource(R.string.history_days, streak))
            SummaryTile(stringResource(R.string.history_best_streak), stringResource(R.string.history_days, calculateBestStreak(sessions)))
        }
        Text(stringResource(R.string.history_weekly_activity), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        WeeklyBars(sessions)
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(stringResource(R.string.history_sessions_tab)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(stringResource(R.string.history_reflections_tab)) })
        }
        if (selectedTab == 0) {
            if (sessions.isEmpty()) {
                EmptyState(stringResource(R.string.history_empty_sessions))
            } else {
                sessions.forEach { SessionCard(it) }
            }
        } else {
            if (reflections.isEmpty()) {
                EmptyState(stringResource(R.string.history_empty_reflections))
            } else {
                reflections.forEach { entry ->
                    ReflectionCard(entry) { scope.launch { MindfulDataRepository.toggleFavorite(context, entry.id) } }
                }
            }
        }
    }
}

@Composable
private fun RowScope.SummaryTile(label: String, value: String) {
    ElevatedCard(modifier = Modifier.weight(1f), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeeklyBars(sessions: List<MeditationSession>) {
    val today = startOfDayMillis(System.currentTimeMillis())
    val values = (6 downTo 0).map { offset ->
        val day = Calendar.getInstance().apply { timeInMillis = today; add(Calendar.DAY_OF_YEAR, -offset) }
        val start = day.timeInMillis
        val end = start + 86_400_000L
        val minutes = sessions.filter { it.completedAt in start until end }.sumOf { it.durationMinutes }
        day.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.US).orEmpty() to minutes
    }
    val max = values.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier.fillMaxWidth().height(132.dp).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEach { (label, minutes) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier.width(24.dp).height((74f * minutes / max).coerceAtLeast(5f).dp)
                        .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                )
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SessionCard(session: MeditationSession) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                stringResource(R.string.history_session_title, session.durationMinutes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(formatDate(session.completedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (session.feeling != null) {
                Text(stringResource(R.string.history_feeling_recorded, session.feeling))
                if (session.note.isNotBlank()) Text(session.note)
            }
        }
    }
}

@Composable
private fun ReflectionCard(entry: ReflectionEntry, onToggleFavorite: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.attitude, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(formatDate(entry.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (entry.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(if (entry.favorite) R.string.history_remove_favorite else R.string.history_add_favorite),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(entry.reflection, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.history_practice, entry.recommendation), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.history_word, entry.word, entry.meaning), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatDate(timestamp: Long): String = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(timestamp))

private fun calculateStreak(sessions: List<MeditationSession>): Int {
    val days = sessions.map { startOfDayMillis(it.completedAt) }.toSet()
    var day = startOfDayMillis(System.currentTimeMillis())
    if (day !in days) day -= 86_400_000L
    var streak = 0
    while (day in days) { streak++; day -= 86_400_000L }
    return streak
}

private fun calculateBestStreak(sessions: List<MeditationSession>): Int {
    val days = sessions.map { startOfDayMillis(it.completedAt) }.toSet().sorted()
    var best = 0
    var current = 0
    var previous: Long? = null
    days.forEach { day ->
        current = if (previous != null && day - previous!! == 86_400_000L) current + 1 else 1
        best = maxOf(best, current)
        previous = day
    }
    return best
}
