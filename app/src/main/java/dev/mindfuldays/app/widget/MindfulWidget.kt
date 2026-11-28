package dev.mindfuldays.app.widget

import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.mindfuldays.app.DESTINATION_EXTRA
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
        val data = MindfulWidgetDataStore.read(context)
        val timer = MindfulDataRepository.timer(context)
        val defaultDuration = MindfulDataRepository.preferencesFlow(context).first().defaultDurationMinutes
        val destinationKey = ActionParameters.Key<String>(DESTINATION_EXTRA)
        val timerDestination = actionParametersOf(destinationKey to "timer")
        val settingsDestination = actionParametersOf(destinationKey to "settings")
        val meditateAction = if (timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED) {
            actionStartActivity<MainActivity>(parameters = timerDestination)
        } else actionRunCallback<StartMeditationAction>()

        provideContent {
            GlanceTheme(colors = ColorProviders(lightColorScheme())) {
                Column(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(ColorProvider(R.color.widget_cream))
                        .cornerRadius(24.dp)
                        .padding(14.dp),
                    verticalAlignment = Alignment.Vertical.Top
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            context.getString(R.string.app_title_caps),
                            style = TextStyle(color = ColorProvider(R.color.widget_sage), fontSize = 12.sp)
                        )
                        Text(
                            context.getString(R.string.widget_attitude_progress, data.attitudeNumber),
                            style = TextStyle(color = ColorProvider(R.color.widget_muted_forest), fontSize = 12.sp)
                        )
                    }
                    Text(
                        data.attitudeTitle,
                        style = TextStyle(color = ColorProvider(R.color.widget_dark_forest), fontSize = 20.sp)
                    )

                    Spacer(GlanceModifier.height(8.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        QuickLink(
                            text = context.getString(R.string.widget_meditate),
                            action = meditateAction
                        )
                        QuickLink(
                            text = context.getString(R.string.widget_new_reflection),
                            action = actionRunCallback<GenerateWidgetReflectionAction>()
                        )
                        QuickLink(
                            text = context.getString(R.string.widget_settings),
                            action = actionStartActivity<MainActivity>(parameters = settingsDestination)
                        )
                    }

                    Spacer(GlanceModifier.height(10.dp))
                    Column(
                        modifier = GlanceModifier.fillMaxWidth()
                            .background(ColorProvider(R.color.widget_reflection_surface))
                            .cornerRadius(16.dp)
                            .padding(12.dp)
                    ) {
                        Text(
                            if (data.generatingReflection) context.getString(R.string.widget_generating_reflection) else data.reflection,
                            maxLines = 3,
                            style = TextStyle(color = ColorProvider(R.color.widget_dark_forest), fontSize = 14.sp)
                        )
                    }

                    Spacer(GlanceModifier.height(10.dp))
                    Column(
                        modifier = GlanceModifier.fillMaxWidth()
                            .background(ColorProvider(R.color.widget_sage_container))
                            .cornerRadius(16.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            context.getString(R.string.widget_meditations_today, data.meditationCountToday),
                            style = TextStyle(color = ColorProvider(R.color.widget_muted_forest), fontSize = 12.sp)
                        )
                        Spacer(GlanceModifier.height(4.dp))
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
                                    TimerControl(
                                        context.getString(R.string.timer_pause),
                                        actionRunCallback<PauseMeditationAction>()
                                    )
                                    TimerControl(
                                        context.getString(R.string.timer_stop),
                                        actionRunCallback<StopMeditationAction>()
                                    )
                                }
                            }
                            TimerStatus.PAUSED -> {
                                Text(
                                    context.getString(R.string.widget_timer_paused, timer.secondsLeft()),
                                    style = TextStyle(color = ColorProvider(R.color.widget_dark_forest), fontSize = 18.sp)
                                )
                                Row(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                    TimerControl(
                                        context.getString(R.string.widget_timer_resume),
                                        actionRunCallback<ResumeMeditationAction>()
                                    )
                                    TimerControl(
                                        context.getString(R.string.timer_stop),
                                        actionRunCallback<StopMeditationAction>()
                                    )
                                }
                            }
                            TimerStatus.FINISHED -> Text(
                                context.getString(R.string.widget_timer_completed),
                                style = TextStyle(color = ColorProvider(R.color.widget_dark_forest), fontSize = 18.sp)
                            )
                            TimerStatus.IDLE -> {
                                Row(
                                    modifier = GlanceModifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Vertical.CenterVertically
                                ) {
                                    Text(
                                        context.getString(R.string.widget_timer_ready, defaultDuration),
                                        modifier = GlanceModifier.width(150.dp),
                                        style = TextStyle(color = ColorProvider(R.color.widget_dark_forest), fontSize = 16.sp)
                                    )
                                    Text(
                                        context.getString(R.string.widget_timer_start),
                                        modifier = GlanceModifier.clickable(actionRunCallback<StartMeditationAction>())
                                            .background(ColorProvider(R.color.widget_sage))
                                            .cornerRadius(14.dp)
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                        style = TextStyle(color = ColorProvider(R.color.widget_button_text), fontSize = 13.sp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(GlanceModifier.height(8.dp))
                    Text(
                        context.getString(R.string.widget_recent_activity),
                        style = TextStyle(color = ColorProvider(R.color.widget_muted_forest), fontSize = 11.sp)
                    )
                    if (data.actions.isEmpty()) {
                        Text(noActivityText(context), style = TextStyle(color = ColorProvider(R.color.widget_muted_forest), fontSize = 12.sp))
                    } else {
                        data.actions.take(3).forEach { action ->
                            Text(action.description, style = TextStyle(color = ColorProvider(R.color.widget_muted_forest), fontSize = 11.sp), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun QuickLink(text: String, action: androidx.glance.action.Action) {
    Text(
        text,
        modifier = GlanceModifier.width(72.dp)
            .padding(end = 5.dp)
            .background(ColorProvider(R.color.widget_sage_container))
            .cornerRadius(14.dp)
            .clickable(action)
            .padding(horizontal = 7.dp, vertical = 8.dp),
        style = TextStyle(color = ColorProvider(R.color.widget_dark_forest), fontSize = 11.sp)
    )
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun TimerControl(text: String, action: androidx.glance.action.Action) {
    Text(
        text,
        modifier = GlanceModifier.padding(end = 14.dp)
            .clickable(action)
            .padding(vertical = 5.dp),
        style = TextStyle(color = ColorProvider(R.color.widget_sage), fontSize = 12.sp)
    )
}

private fun noActivityText(context: Context): String = context.getString(R.string.widget_no_activity)
