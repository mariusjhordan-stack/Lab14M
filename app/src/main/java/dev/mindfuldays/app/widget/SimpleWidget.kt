package dev.mindfuldays.app.widget

import android.content.Context
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.dp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.mindfuldays.app.DESTINATION_EXTRA
import dev.mindfuldays.app.MainActivity
import dev.mindfuldays.app.R

class SimpleWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SimpleWidgetContent()
}

class SimpleWidgetContent : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val title = context.getString(R.string.widget_meditation_title)
        val subtitle = context.getString(R.string.widget_meditation_subtitle)
        val startLabel = context.getString(R.string.widget_start_meditation)
        val settingsLabel = context.getString(R.string.widget_open_settings)
        val destinationKey = androidx.glance.action.ActionParameters.Key<String>(DESTINATION_EXTRA)

        provideContent {
            GlanceTheme(colors = ColorProviders(lightColorScheme())) {
                val widgetHeight = LocalSize.current.height
                Column(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(ColorProvider(R.color.widget_cream))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        title,
                        style = TextStyle(color = ColorProvider(R.color.widget_dark_forest))
                    )
                    if (widgetHeight >= 140.dp) {
                        Text(
                            subtitle,
                            style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                        )
                    }
                    Button(
                        text = startLabel,
                        onClick = actionStartActivity<MainActivity>(
                            parameters = actionParametersOf(destinationKey to "timer_start")
                        ),
                        modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = ColorProvider(R.color.widget_sage),
                            contentColor = ColorProvider(R.color.widget_button_text)
                        )
                    )
                    Text(
                        settingsLabel,
                        modifier = GlanceModifier.padding(top = 6.dp).clickable(
                            actionStartActivity<MainActivity>(
                                parameters = actionParametersOf(destinationKey to "settings")
                            )
                        ),
                        style = TextStyle(color = ColorProvider(R.color.widget_muted_forest))
                    )
                }
            }
        }
    }
}
