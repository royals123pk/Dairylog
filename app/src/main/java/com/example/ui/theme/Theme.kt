package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DairyLogLightColorScheme = lightColorScheme(
    primary = LiquidIndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = LiquidIndigoContainer,
    onPrimaryContainer = OnLiquidIndigoContainer,
    secondary = LiquidTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = LiquidTealContainer,
    onSecondaryContainer = OnLiquidTealContainer,
    tertiary = LiquidCoralTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LiquidCoralContainer,
    onTertiaryContainer = OnLiquidCoralContainer,
    background = GlassCanvasLight,
    onBackground = DeepSlateInk,
    surface = GlassCanvasLight,
    onSurface = DeepSlateInk,
    surfaceVariant = GlassVariantLight,
    onSurfaceVariant = MutedSlateInk,
    surfaceContainerLowest = GlassCardLight,
    surfaceContainerLow = GlassSurfaceLowLight,
    surfaceContainer = GlassSurfaceLowLight,
    surfaceContainerHigh = GlassVariantLight,
    outline = GlassOutlineLight,
    outlineVariant = GlassOutlineSubtleLight,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF470D15)
)

private val DairyLogDarkColorScheme = darkColorScheme(
    primary = LiquidSkyPrimaryDark,
    onPrimary = OnLiquidPrimaryDark,
    primaryContainer = LiquidIndigoContainerDark,
    onPrimaryContainer = LiquidIndigoContainer,
    secondary = LiquidMintSecondaryDark,
    onSecondary = Color(0xFF062E2C),
    secondaryContainer = LiquidTealContainerDark,
    onSecondaryContainer = LiquidTealContainer,
    tertiary = LiquidPeachTertiaryDark,
    onTertiary = Color(0xFF46190B),
    tertiaryContainer = LiquidCoralContainerDark,
    onTertiaryContainer = LiquidCoralContainer,
    background = GlassCanvasDark,
    onBackground = PearlInkDark,
    surface = GlassCanvasDark,
    onSurface = PearlInkDark,
    surfaceVariant = GlassVariantDark,
    onSurfaceVariant = MistInkDark,
    surfaceContainerLowest = GlassCardDark,
    surfaceContainerLow = GlassSurfaceLowDark,
    surfaceContainer = GlassCardDark,
    surfaceContainerHigh = GlassVariantDark,
    outline = GlassOutlineDark,
    outlineVariant = GlassOutlineSubtleDark,
    error = Color(0xFFFFB4BC),
    onError = Color(0xFF63111E),
    errorContainer = Color(0xFF8C1D2D),
    onErrorContainer = Color(0xFFFFDADE)
)

private val DairyLogShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun DaybookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontStyle: com.example.data.JournalFontStyle = com.example.data.JournalFontStyle.EDITORIAL,
    fontScale: com.example.data.JournalFontScale = com.example.data.JournalFontScale.MEDIUM,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DairyLogDarkColorScheme else DairyLogLightColorScheme
    val typography = buildDairyLogTypography(fontStyle = fontStyle, fontScale = fontScale)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = DairyLogShapes,
        content = content
    )
}
