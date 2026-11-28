package dev.mindfuldays.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import dev.mindfuldays.app.data.remote.GeminiApiService
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.data.repository.ReflectionEntry
import dev.mindfuldays.app.timer.TimerController

class StartMeditationAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerController.startDefault(context)
        MindfulWidget().updateAll(context)
    }
}

class ResumeMeditationAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerController.resume(context)
        MindfulWidget().updateAll(context)
    }
}

class PauseMeditationAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerController.pause(context)
        MindfulWidget().updateAll(context)
    }
}

class StopMeditationAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerController.reset(context)
        MindfulWidget().updateAll(context)
    }
}

class GenerateWidgetReflectionAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val data = MindfulWidgetDataStore.read(context)
        MindfulWidgetDataStore.setGeneratingReflection(context, true)
        try {
            val result = GeminiApiService().generateReflectionPackage(data.attitudeTitle, "en")
            MindfulDataRepository.saveReflection(
                context,
                ReflectionEntry(
                    createdAt = System.currentTimeMillis(),
                    attitude = data.attitudeTitle,
                    reflection = result.reflection,
                    recommendation = result.recommendation,
                    word = result.word,
                    meaning = result.meaning
                )
            )
            MindfulWidgetDataStore.saveAttitude(
                context,
                data.attitudeTitle,
                data.attitudeNumber,
                result.reflection,
                isNewReflection = true
            )
        } catch (_: Exception) {
            MindfulWidgetDataStore.saveAttitude(
                context,
                data.attitudeTitle,
                data.attitudeNumber,
                "Meet this moment with openness. One gentle breath is enough to begin again.",
                isNewReflection = true
            )
        } finally {
            MindfulWidgetDataStore.setGeneratingReflection(context, false)
        }
    }
}
