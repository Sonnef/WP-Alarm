package com.antigravity.wpalarm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = DeepNavy,
    primaryContainer = AccentGoldDim,
    background = DeepNavy,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    onBackground = OnSurfaceDark,
    secondary = TextSecondary,
    error = ErrorRed,
    tertiary = SuccessGreen
)

@Composable
fun WPAlarmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
