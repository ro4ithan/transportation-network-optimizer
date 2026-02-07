package com.example.transportation_optimizer.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = CardLight,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = LightBlue,
    secondary = Teal,
    onSecondary = CardLight,
    secondaryContainer = Color(0xFF004D40),
    onSecondaryContainer = TealLight,
    tertiary = Amber,
    onTertiary = CardDark,
    background = SurfaceDark,
    onBackground = CardLight,
    surface = CardDark,
    onSurface = CardLight,
    surfaceVariant = Color(0xFF2D2D2D),
    onSurfaceVariant = Color(0xFFCACACA),
    error = Coral,
    onError = CardLight
)

private val LightColorScheme = lightColorScheme(
    primary = NavyBlue,
    onPrimary = CardLight,
    primaryContainer = LightBlue,
    onPrimaryContainer = NavyBlue,
    secondary = Teal,
    onSecondary = CardLight,
    secondaryContainer = TealLight,
    onSecondaryContainer = Color(0xFF004D40),
    tertiary = Amber,
    onTertiary = CardDark,
    background = SurfaceLight,
    onBackground = Color(0xFF1C1B1F),
    surface = CardLight,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFF0F0F5),
    onSurfaceVariant = Color(0xFF49454F),
    error = ErrorRed,
    onError = CardLight
)

@Composable
fun TransportOptimizationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}