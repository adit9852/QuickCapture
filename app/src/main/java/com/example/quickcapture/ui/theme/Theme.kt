package com.example.quickcapture.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.quickcapture.data.ThemeMode

val QcShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** App theme: Material You colours on Android 12+ when enabled, otherwise the pastel palette. */
@Composable
fun QuickCaptureTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> DarkColors
        else -> LightColors
    }
    CompositionLocalProvider(LocalTypeColors provides if (dark) DarkTypeColors else LightTypeColors) {
        MaterialTheme(colorScheme = colors, typography = QcTypography, shapes = QcShapes, content = content)
    }
}

/** Theme of the black capture windows: always dark, never dynamic. Chips use the light pastels. */
@Composable
fun CaptureTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTypeColors provides LightTypeColors) {
        MaterialTheme(colorScheme = DarkColors, typography = QcTypography, shapes = QcShapes, content = content)
    }
}
