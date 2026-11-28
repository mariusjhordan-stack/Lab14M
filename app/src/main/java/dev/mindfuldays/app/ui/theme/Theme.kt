package dev.mindfuldays.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = LuminousSage,
    onPrimary = DarkForestGreen,
    primaryContainer = MutedForestGreen,
    onPrimaryContainer = WarmOffWhiteText,
    secondary = SoftMutedSage,
    onSecondary = DeepTranquilForestNight,
    tertiary = MutedSand,
    onTertiary = DarkForestGreen,
    background = DeepTranquilForestNight,
    onBackground = WarmOffWhiteText,
    surface = DeepTranquilForestNight,
    onSurface = WarmOffWhiteText,
    surfaceVariant = DeepForestSurfaceVariant,
    onSurfaceVariant = SoftMutedSage,
    outline = ForestOutline
)

private val LightColorScheme = lightColorScheme(
    primary = SageGreen,
    onPrimary = PureWhite,
    primaryContainer = SoftSage,
    onPrimaryContainer = DarkForestGreen,
    secondary = MutedForestGreen,
    onSecondary = PureWhite,
    tertiary = MutedSand,
    onTertiary = DarkForestGreen,
    background = WarmOffWhite,
    onBackground = DarkForestGreen,
    surface = PureWhite,
    onSurface = DarkForestGreen,
    surfaceVariant = SoftSage,
    onSurfaceVariant = DarkForestGreen,
    outline = ForestOutline
)

@Composable
fun MindfulDaysTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is false by default for consistent branding
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Alias for backwards/alternate naming compatibility
@Composable
fun MindfullDaysTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MindfulDaysTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
