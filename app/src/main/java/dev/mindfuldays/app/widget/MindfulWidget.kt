package dev.mindfuldays.app.widget

import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.mindfuldays.app.MainActivity
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.data.repository.TimerStatus
import kotlinx.coroutines.flow.first

class MindfulWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MindfulWidget()
}

class MindfulWidget : GlanceAppWidget() {
    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val meditateLabel = context.getString(R.string.widget_meditate)
        val reflectionLabel = context.getString(R.string.widget_new_reflection)
        val settingsLabel = context.getString(R.string.widget_settings)
        val noActivityLabel = context.getString(R.string.widget_no_activity)
        val timer = MindfulDataRepository.timer(context)
        val defaultDuration = MindfulDataRepository.preferencesFlow(context).first().defaultDurationMinutes
        provideContent {
            GlanceTheme(colors = ColorProviders(lightColorScheme())) {
                val data = MindfulWidgetDataStore.read(context)
                Column(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(ColorProvider(R.color.widget_cream))
                        .cornerRadius(20.dp)
                        .padding(16.dp),
                    verticalAlignment = Alignment.Vertical.Top
                ) {
                    Text(
                        context.getString(R.string.app_title_caps),
                        style = TextStyle(color = ColorProvider(R.color.widget_sage))
                    )
                    Text(
                        data.attitudeTitle,
                        style = TextStyle(color = ColorProvider(R.color.widget_dark_forest))
                    )
                    Text(
                        context.getString(R.string.widget_attitude_progress, data.attitudeNumber),
                        style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    if (data.generatingReflection) {
                        Text(context.getString(R.string.widget_generating_reflection))
                    } else {
                        Text(data.reflection, style = TextStyle(color = ColorProvider(R.color.widget_dark_forest)))
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Text(
                        context.getString(R.string.widget_meditations_today, data.meditationCountToday),
                        style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                    )
                    when (timer.status) {
                        TimerStatus.RUNNING -> {
                            val remoteViews = RemoteViews(context.packageName, R.layout.widget_timer_chronometer)
                            val remainingMillis = (timer.endTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                            remoteViews.setChronometerCountDown(R.id.widget_chronometer, true)
                            remoteViews.setChronometer(
                                R.id.widget_chronometer,
                                SystemClock.elapsedRealtime() + remainingMillis,
                                "%s",
                                true
                            )
                            AndroidRemoteViews(remoteViews, modifier = GlanceModifier.height(38.dp))
                            Row(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(
                                    context.getString(R.string.timer_pause),
                                    modifier = GlanceModifier.padding(end = 16.dp).clickable(
                                        actionRunCallback<PauseMeditationAction>()
                                    ),
                                    style = TextStyle(color = ColorProvider(R.color.widget_sage))
                                )
                                Text(
                                    context.getString(R.string.timer_stop),
                                    modifier = GlanceModifier.clickable(actionRunCallback<StopMeditationAction>()),
                                    style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                                )
                            }
                        }
                        TimerStatus.PAUSED -> {
                            Text(context.getString(R.string.widget_timer_paused, timer.secondsLeft()))
                            Row(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(
                                    context.getString(R.string.widget_timer_resume),
                                    modifier = GlanceModifier.padding(end = 16.dp).clickable(
                                        actionRunCallback<ResumeMeditationAction>()
                                    ),
                                    style = TextStyle(color = ColorProvider(R.color.widget_sage))
                                )
                                Text(
                                    context.getString(R.string.timer_stop),
                                    modifier = GlanceModifier.clickable(actionRunCallback<StopMeditationAction>()),
                                    style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                                )
                            }
                        }
                        TimerStatus.FINISHED -> Text(
                            context.getString(R.string.widget_timer_completed),
                            style = TextStyle(color = ColorProvider(R.color.widget_sage))
                        )
                        TimerStatus.IDLE -> {
                            Text(context.getString(R.string.widget_timer_ready, defaultDuration))
                            Text(
                                context.getString(R.string.widget_timer_start),
                                modifier = GlanceModifier.clickable(actionRunCallback<StartMeditationAction>()),
                                style = TextStyle(color = ColorProvider(R.color.widget_sage))
                            )
                        }
                    }
                    data.actions.take(3).forEach { action ->
                        Text(
                            action.description,
                            style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                        )
                    }
                    if (data.actions.isEmpty()) {
                        Text(noActivityLabel, style = TextStyle(color = ColorProvider(R.color.widget_muted_forest)))
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        val meditationShortcut = if (
                            timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED
                        ) {
                            actionStartActivity<MainActivity>(
                                parameters = androidx.glance.action.actionParametersOf(
                                    androidx.glance.action.ActionParameters.Key<String>("destination") to "timer"
                                )
                            )
                        } else actionRunCallback<StartMeditationAction>()
                        Text(
                            meditateLabel,
                            modifier = GlanceModifier.padding(end = 8.dp).clickable(meditationShortcut),
                            style = TextStyle(color = ColorProvider(R.color.widget_sage))
                        )
                        Text(
                            reflectionLabel,
                            modifier = GlanceModifier.padding(end = 8.dp).clickable(
                                actionRunCallback<GenerateWidgetReflectionAction>()
                            ),
                            style = TextStyle(color = ColorProvider(R.color.widget_sage))
                        )
                        Text(
                            settingsLabel,
                            modifier = GlanceModifier.clickable(
                                actionStartActivity<MainActivity>(
                                    parameters = androidx.glance.action.actionParametersOf(
                                        androidx.glance.action.ActionParameters.Key<String>("destination") to "settings"
                                    )
                                )
                            ),
                            style = TextStyle(color = ColorProvider(R.color.widget_sage))
                        )
                    }
                }
            }
        }
    }
}
