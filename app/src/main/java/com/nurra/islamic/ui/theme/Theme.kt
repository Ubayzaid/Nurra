package com.nurra.islamic.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nurra.islamic.repository.AppSettings
import com.nurra.islamic.repository.AppThemeColor
import com.nurra.islamic.repository.AppThemeMode

private fun buildCustomColorScheme(themeColor: AppThemeColor, isDark: Boolean, isAmoled: Boolean): ColorScheme {
    val primaryColor = when (themeColor) {
        AppThemeColor.EMERALD -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
        AppThemeColor.TEAL -> if (isDark) Color(0xFF5EEAD4) else Color(0xFF0D9488)
        AppThemeColor.INDIGO -> if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
        AppThemeColor.AMBER -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
        AppThemeColor.ROSE -> if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    }

    val primaryContainer = when (themeColor) {
        AppThemeColor.EMERALD -> if (isDark) Color(0xFF132A4C) else Color(0xFFCCFBF1)
        AppThemeColor.TEAL -> if (isDark) Color(0xFF115E59) else Color(0xFFE6FFFA)
        AppThemeColor.INDIGO -> if (isDark) Color(0xFF312E81) else Color(0xFFE0E7FF)
        AppThemeColor.AMBER -> if (isDark) Color(0xFF452003) else Color(0xFFFEF3C7)
        AppThemeColor.ROSE -> if (isDark) Color(0xFF881337) else Color(0xFFFFE4E6)
    }

    val onPrimaryContainer = when (themeColor) {
        AppThemeColor.EMERALD -> if (isDark) Color(0xFF99F6E4) else Color(0xFF042F2C)
        AppThemeColor.TEAL -> if (isDark) Color(0xFFCCFBF1) else Color(0xFF042F2C)
        AppThemeColor.INDIGO -> if (isDark) Color(0xFFE0E7FF) else Color(0xFF1E1B4B)
        AppThemeColor.AMBER -> if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)
        AppThemeColor.ROSE -> if (isDark) Color(0xFFFECDD3) else Color(0xFF4C0519)
    }

    if (isAmoled) {
        return darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.Black,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = Color(0xFFFBBF24),
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF452003),
            onSecondaryContainer = Color(0xFFFEF3C7),
            background = Color(0xFF000000),         // PURE AMOLED BLACK (#000000)
            surface = Color(0xFF000000),            // PURE AMOLED SURFACE (#000000)
            surfaceVariant = Color(0xFF111111),
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFFCBD5E1)
        )
    }

    return if (isDark) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.Black,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = Color(0xFFFBBF24),
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF452003),
            onSecondaryContainer = Color(0xFFFEF3C7),
            background = Color(0xFF0B1329),         // Slate Dark Background
            surface = Color(0xFF1E293B),            // Surface Container Card
            surfaceVariant = Color(0xFF1E293B),
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFFCBD5E1)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = Color(0xFFB45309),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFEF3C7),
            onSecondaryContainer = Color(0xFF78350F),
            background = Color(0xFFF1F5F9),        // Rich Soft Slate Light Background (#F1F5F9)
            surface = Color(0xFFFFFFFF),           // Crisp White Card Surface (#FFFFFF)
            surfaceVariant = Color(0xFFE2E8F0),
            onBackground = Color(0xFF0F172A),
            onSurface = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF334155)
        )
    }
}

@Composable
fun NurraTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemInDark = isSystemInDarkTheme()

    val useDarkTheme = when (settings.themeMode) {
        AppThemeMode.SYSTEM -> systemInDark
        AppThemeMode.LIGHT, AppThemeMode.DYNAMIC_LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.DYNAMIC_DARK, AppThemeMode.AMOLED -> true
    }

    val isAmoled = settings.themeMode == AppThemeMode.AMOLED || (settings.isAmoledBlackEnabled && useDarkTheme)
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.isDynamicColorEnabled

    val colorScheme = when {
        isAmoled -> {
            val base = if (supportsDynamic) dynamicDarkColorScheme(context) else buildCustomColorScheme(settings.appThemeColor, true, true)
            base.copy(
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceVariant = Color(0xFF111111)
            )
        }
        supportsDynamic && useDarkTheme -> dynamicDarkColorScheme(context)
        supportsDynamic && !useDarkTheme -> dynamicLightColorScheme(context)
        else -> buildCustomColorScheme(settings.appThemeColor, useDarkTheme, false)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()

            val windowInsetsController = WindowCompat.getInsetsController(window, view)
            windowInsetsController.isAppearanceLightStatusBars = !useDarkTheme
            windowInsetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
