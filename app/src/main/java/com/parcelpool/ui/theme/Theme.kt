package com.parcelpool.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary              = Indigo600,
    onPrimary            = androidx.compose.ui.graphics.Color.White,
    primaryContainer     = Indigo50,
    onPrimaryContainer   = Indigo900,
    secondary            = Amber600,
    onSecondary          = androidx.compose.ui.graphics.Color.White,
    secondaryContainer   = Color(0xFFFFF8E1),
    onSecondaryContainer = Amber800,
    tertiary             = Teal600,
    onTertiary           = androidx.compose.ui.graphics.Color.White,
    background           = Slate50,
    onBackground         = Slate900,
    surface              = androidx.compose.ui.graphics.Color.White,
    onSurface            = Slate800,
    surfaceVariant       = Slate100,
    onSurfaceVariant     = Slate500,
    outline              = Slate200,
    error                = RedError,
    onError              = androidx.compose.ui.graphics.Color.White
)

private fun Color(value: Long) = androidx.compose.ui.graphics.Color(value.toInt())

@Composable
fun ParcelPoolTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = LightColorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = LightColorScheme,
        typography  = ParcelPoolTypography,
        content     = content
    )
}
