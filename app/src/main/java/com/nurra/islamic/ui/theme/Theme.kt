package com.nurra.islamic.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.nurra.islamic.repository.AppSettings
import com.nurra.islamic.repository.AppThemeColor
import com.nurra.islamic.repository.AppThemeMode

// Enforce High Contrast on Dynamic Dark Color Schemes (Prevents MIUI/wallpaper white-on-white text)
private fun ColorScheme.enforceHighContrastDark(): ColorScheme {
    return this.copy(
        primaryContainer = Color(0xFF132A4C),
        onPrimaryContainer = Color(0xFF93C5FD),
        onBackground = Color(0xFFFFFFFF),
        onSurface = Color(0xFFFFFFFF),
        onSurfaceVariant = Color(0xFFCBD5E1),
        onPrimary = Color(0xFF000000),
        onSecondary = Color(0xFF000000),
        onSecondaryContainer = Color(0xFFFFFBEB)
    )
}

// Enforce High Contrast on Dynamic Light Color Schemes (Prevents washed-out dark-on-dark text)
private fun ColorScheme.enforceHighContrastLight(): ColorScheme {
    return this.copy(
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        onBackground = Color(0xFF0F172A),
        onSurface = Color(0xFF0F172A),
        onSurfaceVariant = Color(0xFF475569),
        onPrimary = Color(0xFFFFFFFF),
        onSecondary = Color(0xFFFFFFFF),
        onSecondaryContainer = Color(0xFF78350F)
    )
}

private fun buildCustomColorScheme(themeColor: AppThemeColor, isDark: Boolean, isAmoled: Boolean): ColorScheme {
    val primaryColor = when (themeColor) {
        AppThemeColor.EMERALD -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
        AppThemeColor.SAPPHIRE -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
        AppThemeColor.AMETHYST -> if (isDark) Color(0xFFA78BFA) else Color(0xFF6D28D9)
        AppThemeColor.AMBER -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
        AppThemeColor.SLATE -> if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
    }

    val primaryContainer = when (themeColor) {
        AppThemeColor.EMERALD -> if (isDark) Color(0xFF132A4C) else Color(0xFFCCFBF1)
        AppThemeColor.SAPPHIRE -> if (isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE)
        AppThemeColor.AMETHYST -> if (isDark) Color(0xFF4C1D95) else Color(0xFFEDE9FE)
        AppThemeColor.AMBER -> if (isDark) Color(0xFF452003) else Color(0xFFFEF3C7)
        AppThemeColor.SLATE -> if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    }

    val onPrimaryContainer = when (themeColor) {
        AppThemeColor.EMERALD -> if (isDark) Color(0xFF99F6E4) else Color(0xFF042F2C)
        AppThemeColor.SAPPHIRE -> if (isDark) Color(0xFFBFDBFE) else Color(0xFF1E3A8A)
        AppThemeColor.AMETHYST -> if (isDark) Color(0xFFDDD6FE) else Color(0xFF3B0764)
        AppThemeColor.AMBER -> if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)
        AppThemeColor.SLATE -> if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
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
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF0F1217),            // Subtly elevated surface (#0F1217) for visual hierarchy
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF1B2028),     // Elevated card container (#1B2028)
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF3B4754),
            outlineVariant = Color(0xFF232B34)
        )
    } else if (isDark) {
        return darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.Black,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = Color(0xFFFBBF24),
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF452003),
            onSecondaryContainer = Color(0xFFFEF3C7),
            background = Color(0xFF0F172A),         // Rich Charcoal Slate (#0F172A)
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF1E293B),            // Tonal Dark Slate Surface
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF334155),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF475569),
            outlineVariant = Color(0xFF334155)
        )
    } else {
        return lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = Color(0xFFB45309),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFEF3C7),
            onSecondaryContainer = Color(0xFF78350F),
            background = Color(0xFFF8FAFC),         // Soft non-glaring off-white slate
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),            // Pure white card surface
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),     // Subtle slate container
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0)
        )
    }
}

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun NurraTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemInDark = isSystemInDarkTheme()

    // AMOLED Black is ONLY allowed in Dark mode (automatically disabled in Light mode)
    val isAmoled = settings.isAmoledBlackEnabled && (settings.themeMode != AppThemeMode.LIGHT && settings.themeMode != AppThemeMode.DYNAMIC_LIGHT)

    val isDark = when {
        isAmoled -> true
        settings.themeMode == AppThemeMode.DARK || settings.themeMode == AppThemeMode.DYNAMIC_DARK || settings.themeMode == AppThemeMode.AMOLED -> true
        settings.themeMode == AppThemeMode.LIGHT || settings.themeMode == AppThemeMode.DYNAMIC_LIGHT -> false
        else -> systemInDark
    }

    val colorScheme = when {
        // Dynamic Color on Android 12+ (API 31+) if enabled
        settings.isDynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isAmoled) {
                val dynamicDark = dynamicDarkColorScheme(context).enforceHighContrastDark()
                dynamicDark.copy(
                    background = Color(0xFF000000),
                    surface = Color(0xFF0F1217),
                    surfaceVariant = Color(0xFF1B2028)
                )
            } else if (isDark) {
                dynamicDarkColorScheme(context).enforceHighContrastDark()
            } else {
                dynamicLightColorScheme(context).enforceHighContrastLight()
            }
        }

        // Custom Brand Theme Color Palette when Dynamic Color is disabled
        else -> buildCustomColorScheme(settings.appThemeColor, isDark = isDark, isAmoled = isAmoled)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ExpressiveShapes,
        content = content
    )
}
