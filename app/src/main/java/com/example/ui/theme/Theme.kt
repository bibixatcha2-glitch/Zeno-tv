package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ZenoDarkColorScheme = darkColorScheme(
    primary = ZenoCrimson,
    onPrimary = Color.White,
    primaryContainer = ZenoCrimsonContainer,
    onPrimaryContainer = ZenoCrimsonBright,
    secondary = ZenoGold,
    onSecondary = ZenoObsidian,
    secondaryContainer = ZenoSurfaceHighest,
    onSecondaryContainer = ZenoGold,
    tertiary = ZenoCyan,
    onTertiary = ZenoObsidian,
    background = ZenoObsidian,
    onBackground = ZenoTextPrimary,
    surface = ZenoSurfaceDark,
    onSurface = ZenoTextPrimary,
    surfaceVariant = ZenoSurfaceElevated,
    onSurfaceVariant = ZenoTextSecondary,
    surfaceContainerLowest = ZenoObsidian,
    surfaceContainerLow = ZenoSurfaceDark,
    surfaceContainer = ZenoSurfaceElevated,
    surfaceContainerHigh = ZenoSurfaceHighest,
    surfaceContainerHighest = ZenoBorderSubtle,
    outline = ZenoBorderSubtle,
    outlineVariant = Color(0xFF21232B),
    error = ZenoError,
    onError = Color.White,
)

val ZenoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun ZenoTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ZenoDarkColorScheme,
        typography = ZenoTypography,
        shapes = ZenoShapes,
        content = content
    )
}
