package dev.mindfuldays.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import kotlin.math.ceil

private val Context.mindfulDataStore by preferencesDataStore(name = "mindful_days")

enum class TimerStatus { IDLE, RUNNING, PAUSED, FINISHED }

data class TimerState(
    val durationMinutes: Int = 10,
    val status: TimerStatus = TimerStatus.IDLE,
    val endTimeMillis: Long = 0L,
    val remainingSeconds: Int = 600
) {
    fun secondsLeft(now: Long = System.currentTimeMillis()): Int = when (status) {
        TimerStatus.RUNNING -> ceil((endTimeMillis - now).coerceAtLeast(0L) / 1000.0).toInt()
        TimerStatus.PAUSED -> remainingSeconds
        TimerStatus.IDLE, TimerStatus.FINISHED -> 0
    }
}

data class MeditationSession(
    val id: String = UUID.randomUUID().toString(),
    val completedAt: Long,
    val durationMinutes: Int,
    val feeling: Int? = null,
    val note: String = ""
)

data class ReflectionEntry(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long,
    val attitude: String,
    val reflection: String,
    val recommendation: String,
    val word: String,
    val meaning: String,
    val favorite: Boolean = false
)

data class AppPreferences(
    val defaultDurationMinutes: Int = 10,
    val selectedAttitudeId: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val darkMode: Boolean = false,
    val attitudeReminderEnabled: Boolean = false,
    val attitudeReminderHour: Int = 9,
    val attitudeReminderMinute: Int = 0,
    val meditationReminderEnabled: Boolean = false,
    val meditationReminderHour: Int = 20,
    val meditationReminderMinute: Int = 0
)

object MindfulDataRepository {
    private val timerDuration = intPreferencesKey("timer_duration")
    private val timerStatus = stringPreferencesKey("timer_status")
    private val timerEnd = androidx.datastore.preferences.core.longPreferencesKey("timer_end_time")
    private val timerRemaining = intPreferencesKey("timer_remaining")
    private val defaultDuration = intPreferencesKey("default_duration")
    private val selectedAttitude = intPreferencesKey("selected_attitude")
    private val soundEnabled = booleanPreferencesKey("sound_enabled")
    private val vibrationEnabled = booleanPreferencesKey("vibration_enabled")
    private val darkMode = booleanPreferencesKey("dark_mode")
    private val attitudeReminderEnabled = booleanPreferencesKey("attitude_reminder_enabled")
    private val attitudeReminderHour = intPreferencesKey("attitude_reminder_hour")
    private val attitudeReminderMinute = intPreferencesKey("attitude_reminder_minute")
    private val meditationReminderEnabled = booleanPreferencesKey("meditation_reminder_enabled")
    private val meditationReminderHour = intPreferencesKey("meditation_reminder_hour")
    private val meditationReminderMinute = intPreferencesKey("meditation_reminder_minute")
    private val sessionsJson = stringPreferencesKey("sessions_json")
    private val reflectionsJson = stringPreferencesKey("reflections_json")
    private val onboardingComplete = booleanPreferencesKey("onboarding_complete")

    fun timerFlow(context: Context): Flow<TimerState> = context.mindfulDataStore.data.map(::timerFrom)

    suspend fun timer(context: Context): TimerState = timerFlow(context).first()

    fun preferencesFlow(context: Context): Flow<AppPreferences> = context.mindfulDataStore.data.map { p ->
        AppPreferences(
            defaultDurationMinutes = p[defaultDuration] ?: 10,
            selectedAttitudeId = p[selectedAttitude] ?: 0,
            soundEnabled = p[soundEnabled] ?: true,
            vibrationEnabled = p[vibrationEnabled] ?: true,
            darkMode = p[darkMode] ?: false,
            attitudeReminderEnabled = p[attitudeReminderEnabled] ?: false,
            attitudeReminderHour = p[attitudeReminderHour] ?: 9,
            attitudeReminderMinute = p[attitudeReminderMinute] ?: 0,
            meditationReminderEnabled = p[meditationReminderEnabled] ?: false,
            meditationReminderHour = p[meditationReminderHour] ?: 20,
            meditationReminderMinute = p[meditationReminderMinute] ?: 0
        )
    }

    fun sessionsFlow(context: Context): Flow<List<MeditationSession>> =
        context.mindfulDataStore.data.map { readSessions(it[sessionsJson]) }

    fun reflectionsFlow(context: Context): Flow<List<ReflectionEntry>> =
        context.mindfulDataStore.data.map { readReflections(it[reflectionsJson]) }

    suspend fun setDuration(context: Context, minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 180)
        context.mindfulDataStore.edit { prefs ->
            prefs[timerDuration] = safeMinutes
            prefs[timerStatus] = TimerStatus.IDLE.name
            prefs[timerEnd] = 0L
            prefs[timerRemaining] = safeMinutes * 60
        }
    }

    suspend fun startTimer(context: Context, durationMinutes: Int? = null) {
        context.mindfulDataStore.edit { prefs ->
            val minutes = (durationMinutes ?: prefs[timerDuration] ?: prefs[defaultDuration] ?: 10)
                .coerceIn(1, 180)
            prefs[timerDuration] = minutes
            prefs[timerStatus] = TimerStatus.RUNNING.name
            prefs[timerEnd] = System.currentTimeMillis() + minutes * 60_000L
            prefs[timerRemaining] = minutes * 60
        }
    }

    suspend fun pauseTimer(context: Context) {
        context.mindfulDataStore.edit { prefs ->
            val current = timerFrom(prefs)
            if (current.status == TimerStatus.RUNNING) {
                prefs[timerRemaining] = current.secondsLeft()
                prefs[timerStatus] = TimerStatus.PAUSED.name
                prefs[timerEnd] = 0L
            }
        }
    }

    suspend fun resumeTimer(context: Context) {
        context.mindfulDataStore.edit { prefs ->
            val current = timerFrom(prefs)
            if (current.status == TimerStatus.PAUSED) {
                prefs[timerStatus] = TimerStatus.RUNNING.name
                prefs[timerEnd] = System.currentTimeMillis() + current.remainingSeconds * 1000L
            }
        }
    }

    suspend fun resetTimer(context: Context) {
        context.mindfulDataStore.edit { prefs ->
            val minutes = prefs[timerDuration] ?: prefs[defaultDuration] ?: 10
            prefs[timerStatus] = TimerStatus.IDLE.name
            prefs[timerEnd] = 0L
            prefs[timerRemaining] = minutes * 60
        }
    }

    suspend fun finishTimer(context: Context): MeditationSession? {
        var completed: MeditationSession? = null
        context.mindfulDataStore.edit { prefs ->
            val current = timerFrom(prefs)
            if (current.status == TimerStatus.RUNNING && current.endTimeMillis <= System.currentTimeMillis()) {
                completed = MeditationSession(
                    completedAt = System.currentTimeMillis(),
                    durationMinutes = current.durationMinutes
                )
                val allSessions = (listOf(completed!!) + readSessions(prefs[sessionsJson])).take(500)
                prefs[sessionsJson] = sessionsToJson(allSessions)
                prefs[timerStatus] = TimerStatus.FINISHED.name
                prefs[timerEnd] = 0L
                prefs[timerRemaining] = 0
            }
        }
        return completed
    }

    suspend fun saveFeeling(context: Context, sessionId: String, feeling: Int, note: String) {
        context.mindfulDataStore.edit { prefs ->
            val sessions = readSessions(prefs[sessionsJson]).map {
                if (it.id == sessionId) it.copy(feeling = feeling.coerceIn(1, 5), note = note) else it
            }
            prefs[sessionsJson] = sessionsToJson(sessions)
        }
    }

    suspend fun saveReflection(context: Context, entry: ReflectionEntry) {
        context.mindfulDataStore.edit { prefs ->
            prefs[reflectionsJson] = reflectionsToJson(
                (listOf(entry) + readReflections(prefs[reflectionsJson])).take(300)
            )
        }
    }

    suspend fun toggleFavorite(context: Context, id: String) {
        context.mindfulDataStore.edit { prefs ->
            prefs[reflectionsJson] = reflectionsToJson(
                readReflections(prefs[reflectionsJson]).map { if (it.id == id) it.copy(favorite = !it.favorite) else it }
            )
        }
    }

    suspend fun savePreferences(context: Context, value: AppPreferences) {
        context.mindfulDataStore.edit { prefs ->
            prefs[defaultDuration] = value.defaultDurationMinutes.coerceIn(1, 180)
            if (timerFrom(prefs).status == TimerStatus.IDLE || timerFrom(prefs).status == TimerStatus.FINISHED) {
                prefs[timerDuration] = value.defaultDurationMinutes.coerceIn(1, 180)
                prefs[timerRemaining] = value.defaultDurationMinutes.coerceIn(1, 180) * 60
            }
            prefs[selectedAttitude] = value.selectedAttitudeId.coerceIn(0, 9)
            prefs[soundEnabled] = value.soundEnabled
            prefs[vibrationEnabled] = value.vibrationEnabled
            prefs[darkMode] = value.darkMode
            prefs[attitudeReminderEnabled] = value.attitudeReminderEnabled
            prefs[attitudeReminderHour] = value.attitudeReminderHour
            prefs[attitudeReminderMinute] = value.attitudeReminderMinute
            prefs[meditationReminderEnabled] = value.meditationReminderEnabled
            prefs[meditationReminderHour] = value.meditationReminderHour
            prefs[meditationReminderMinute] = value.meditationReminderMinute
        }
    }

    suspend fun setOnboardingComplete(context: Context) {
        context.mindfulDataStore.edit { it[onboardingComplete] = true }
    }

    fun onboardingFlow(context: Context): Flow<Boolean> =
        context.mindfulDataStore.data.map { it[onboardingComplete] ?: false }

    suspend fun addManualReflection(
        context: Context,
        attitude: String,
        reflection: String,
        recommendation: String = "Take one mindful breath before your next task.",
        word: String = "Presence",
        meaning: String = "Noticing this moment with openness."
    ): ReflectionEntry = ReflectionEntry(
        createdAt = System.currentTimeMillis(),
        attitude = attitude,
        reflection = reflection,
        recommendation = recommendation,
        word = word,
        meaning = meaning
    ).also { saveReflection(context, it) }

    private fun timerFrom(p: Preferences): TimerState {
        val minutes = p[timerDuration] ?: 10
        val status = runCatching { TimerStatus.valueOf(p[timerStatus] ?: TimerStatus.IDLE.name) }
            .getOrDefault(TimerStatus.IDLE)
        return TimerState(minutes, status, p[timerEnd] ?: 0L, p[timerRemaining] ?: minutes * 60)
    }

    private fun readSessions(raw: String?): List<MeditationSession> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            MeditationSession(
                id = item.optString("id", UUID.randomUUID().toString()),
                completedAt = item.getLong("completedAt"),
                durationMinutes = item.getInt("durationMinutes"),
                feeling = if (item.has("feeling") && !item.isNull("feeling")) item.getInt("feeling") else null,
                note = item.optString("note", "")
            )
        }
    }.getOrDefault(emptyList())

    private fun sessionsToJson(sessions: List<MeditationSession>): String = JSONArray().apply {
        sessions.forEach { session ->
            put(JSONObject().put("id", session.id).put("completedAt", session.completedAt)
                .put("durationMinutes", session.durationMinutes).put("feeling", session.feeling)
                .put("note", session.note))
        }
    }.toString()

    private fun readReflections(raw: String?): List<ReflectionEntry> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ReflectionEntry(
                id = item.optString("id", UUID.randomUUID().toString()),
                createdAt = item.getLong("createdAt"),
                attitude = item.optString("attitude"),
                reflection = item.optString("reflection"),
                recommendation = item.optString("recommendation"),
                word = item.optString("word"),
                meaning = item.optString("meaning"),
                favorite = item.optBoolean("favorite", false)
            )
        }
    }.getOrDefault(emptyList())

    private fun reflectionsToJson(reflections: List<ReflectionEntry>): String = JSONArray().apply {
        reflections.forEach { entry ->
            put(JSONObject().put("id", entry.id).put("createdAt", entry.createdAt)
                .put("attitude", entry.attitude).put("reflection", entry.reflection)
                .put("recommendation", entry.recommendation).put("word", entry.word)
                .put("meaning", entry.meaning).put("favorite", entry.favorite))
        }
    }.toString()
}

fun startOfDayMillis(timeMillis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = timeMillis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis
