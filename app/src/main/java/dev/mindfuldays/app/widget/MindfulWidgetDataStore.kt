package dev.mindfuldays.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dev.mindfuldays.app.R
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetAction(val description: String, val timestamp: Long)

data class MindfulWidgetData(
    val attitudeTitle: String = "Gratitude",
    val attitudeNumber: Int = 8,
    val reflection: String = "Notice one small thing today that you can appreciate.",
    val meditationCountToday: Int = 0,
    val actions: List<WidgetAction> = emptyList(),
    val generatingReflection: Boolean = false
)

object MindfulWidgetDataStore {
    private const val PREFS = "mindful_widget_data"
    private const val KEY_ATTITUDE = "attitude"
    private const val KEY_ATTITUDE_NUMBER = "attitude_number"
    private const val KEY_REFLECTION = "reflection"
    private const val KEY_MEDITATION_COUNT = "meditation_count"
    private const val KEY_MEDITATION_DATE = "meditation_date"
    private const val KEY_ACTIONS = "actions"
    private const val KEY_GENERATING = "generating_reflection"

    fun read(context: Context): MindfulWidgetData {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = dateKey(System.currentTimeMillis())
        val actions = runCatching {
            val json = JSONArray(prefs.getString(KEY_ACTIONS, "[]"))
            (0 until json.length()).map { index ->
                val item = json.getJSONObject(index)
                WidgetAction(item.getString("description"), item.getLong("timestamp"))
            }
        }.getOrDefault(emptyList())
        return MindfulWidgetData(
            attitudeTitle = prefs.getString(KEY_ATTITUDE, null) ?: "Gratitude",
            attitudeNumber = prefs.getInt(KEY_ATTITUDE_NUMBER, 8),
            reflection = prefs.getString(KEY_REFLECTION, null)
                ?: "Notice one small thing today that you can appreciate.",
            meditationCountToday = if (prefs.getString(KEY_MEDITATION_DATE, null) == today) {
                prefs.getInt(KEY_MEDITATION_COUNT, 0)
            } else 0,
            actions = actions,
            generatingReflection = prefs.getBoolean(KEY_GENERATING, false)
        )
    }

    suspend fun setGeneratingReflection(context: Context, generating: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GENERATING, generating).apply()
        MindfulWidget().updateAll(context)
    }

    suspend fun saveAttitude(
        context: Context,
        title: String,
        number: Int,
        reflection: String,
        isNewReflection: Boolean
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val reflectionToSave = if (!isNewReflection && prefs.contains(KEY_REFLECTION)) {
            prefs.getString(KEY_REFLECTION, reflection) ?: reflection
        } else reflection
        prefs.edit()
            .putString(KEY_ATTITUDE, title)
            .putInt(KEY_ATTITUDE_NUMBER, number)
            .putString(KEY_REFLECTION, reflectionToSave)
            .apply()
        if (isNewReflection) addAction(context, "Reflection: $title")
        MindfulWidget().updateAll(context)
    }

    suspend fun recordMeditation(context: Context, durationMinutes: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = dateKey(System.currentTimeMillis())
        val count = if (prefs.getString(KEY_MEDITATION_DATE, null) == today) {
            prefs.getInt(KEY_MEDITATION_COUNT, 0)
        } else 0
        prefs.edit()
            .putString(KEY_MEDITATION_DATE, today)
            .putInt(KEY_MEDITATION_COUNT, count + 1)
            .apply()
        val time = SimpleDateFormat("h:mm a", Locale.US).format(Date())
        addAction(context, "Meditation $durationMinutes min · today $time")
        MindfulWidget().updateAll(context)
    }

    private fun addAction(context: Context, description: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val actions = JSONArray(prefs.getString(KEY_ACTIONS, "[]"))
        val updated = JSONArray().put(JSONObject().put("description", description)
            .put("timestamp", System.currentTimeMillis()))
        for (index in 0 until minOf(actions.length(), 2)) updated.put(actions.getJSONObject(index))
        prefs.edit().putString(KEY_ACTIONS, updated.toString()).apply()
    }

    private fun dateKey(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestamp))
}
