package com.example.badmintonbookingapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = BadmiPrimary,
    onPrimary = BadmiTextWhite,
    primaryContainer = Color(0xFFD2EBE0),
    onPrimaryContainer = BadmiPrimaryDeep,
    secondary = BadmiMint,
    onSecondary = BadmiTextWhite,
    secondaryContainer = Color(0xFFE4F7EE),
    onSecondaryContainer = BadmiPrimaryDark,
    background = Color(0xFFF7FAF8),
    onBackground = Color(0xFF16251F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16251F),
    surfaceVariant = Color(0xFFF0F5F2),
    onSurfaceVariant = Color(0xFF6B7E76),
    outline = Color(0xFFE2ECE7),
    error = BadmiDanger,
    onError = BadmiTextWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = BadmiMint,
    onPrimary = BadmiPrimaryDeep,
    primaryContainer = BadmiPrimaryDark,
    onPrimaryContainer = Color(0xFFE4F7EE),
    secondary = BadmiMint,
    onSecondary = BadmiPrimaryDeep,
    background = Color(0xFF0D1512),
    onBackground = Color(0xFFF1F7F4),
    surface = Color(0xFF16221D),
    onSurface = Color(0xFFF1F7F4),
    surfaceVariant = Color(0xFF1E2E27),
    onSurfaceVariant = Color(0xFFA7BCB3),
    outline = Color(0xFF283D34),
    error = BadmiDanger,
    onError = BadmiTextWhite
)

@Composable
fun BadmintonBookingAppTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    BadmiThemeState.isDark = darkTheme
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                @Suppress("DEPRECATION")
                window.statusBarColor = colorScheme.background.toArgb()
            }
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
