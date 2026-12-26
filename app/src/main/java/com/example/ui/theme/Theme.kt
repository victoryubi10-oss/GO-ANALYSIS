package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val GoAnalysisDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = DarkSurface3,
    onPrimaryContainer = PureWhite,
    secondary = LemonGreen,
    onSecondary = MidnightNavy,
    secondaryContainer = BullishGreenContainer,
    onSecondaryContainer = LemonGreen,
    tertiary = InfoCyan,
    onTertiary = MidnightNavy,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = MidnightNavy,
    onSurface = PureWhite,
    surfaceVariant = DarkSurface1,
    onSurfaceVariant = NeutralGrey,
    surfaceContainerLowest = DarkSurface0,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = DarkSurface1,
    surfaceContainerHigh = DarkSurface2,
    surfaceContainerHighest = DarkSurface3,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = BearishRed,
    onError = PureWhite,
    errorContainer = BearishRedContainer,
    onErrorContainer = BearishRed,
)

private val GoAnalysisLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = MidnightNavy,
    secondary = LemonGreenDark,
    onSecondary = PureWhite,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = ElectricBlueDeep,
    onTertiary = PureWhite,
    background = LightBackground,
    onBackground = MidnightNavy,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = PureWhite,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

val GoAnalysisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GoAnalysisTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GoAnalysisDarkColorScheme else GoAnalysisLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(darkTheme) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val wantLightBars = !darkTheme
                if (controller.isAppearanceLightStatusBars != wantLightBars) {
                    controller.isAppearanceLightStatusBars = wantLightBars
                }
                if (controller.isAppearanceLightNavigationBars != wantLightBars) {
                    controller.isAppearanceLightNavigationBars = wantLightBars
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GoAnalysisTypography,
        shapes = GoAnalysisShapes,
        content = content,
    )
}
