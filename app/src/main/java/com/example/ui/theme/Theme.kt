package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

fun getCustomColorScheme(themeName: String, isDark: Boolean): ColorScheme {
    return when (themeName) {
        "Claude Charcoal" -> darkColorScheme(
            primary = ClaudeTerracottaDark,
            onPrimary = Color(0xFF1A1916),
            primaryContainer = Color(0xFF47251A),
            onPrimaryContainer = Color(0xFFFADCD0),
            secondary = ClaudeSageDark,
            onSecondary = Color(0xFF1A1916),
            tertiary = GoldBadge,
            background = ClaudeDarkBg,
            onBackground = ClaudeDarkInk,
            surface = ClaudeDarkSurface,
            surfaceVariant = ClaudeDarkVariant,
            onSurface = ClaudeDarkInk,
            onSurfaceVariant = ClaudeDarkMutedInk,
            outline = ClaudeDarkOutline,
            outlineVariant = ClaudeDarkOutline
        )
        "Indigo Classic" -> {
            if (isDark) {
                darkColorScheme(
                    primary = NovaIndigoSecondary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF312E81),
                    onPrimaryContainer = Color(0xFFE0E7FF),
                    secondary = NovaIndigoTertiary,
                    background = DarkBackground,
                    surface = DarkSurface,
                    surfaceVariant = DarkSurfaceVariant,
                    onSurface = DarkOnSurface,
                    onSurfaceVariant = DarkOnSurfaceVariant
                )
            } else {
                lightColorScheme(
                    primary = NovaIndigoPrimary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE0E7FF),
                    onPrimaryContainer = Color(0xFF312E81),
                    secondary = NovaIndigoTertiary,
                    background = LightBackground,
                    surface = LightSurface,
                    surfaceVariant = LightSurfaceVariant,
                    onSurface = LightOnSurface,
                    onSurfaceVariant = LightOnSurfaceVariant
                )
            }
        }
        "Emerald Focus" -> {
            if (isDark) {
                darkColorScheme(
                    primary = EmeraldSecondary,
                    onPrimary = Color.Black,
                    primaryContainer = Color(0xFF064E3B),
                    onPrimaryContainer = Color(0xFFA7F3D0),
                    secondary = EmeraldTertiary,
                    background = Color(0xFF06140E),
                    surface = Color(0xFF0D231A),
                    surfaceVariant = Color(0xFF133326),
                    onSurface = Color(0xFFECFDF5),
                    onSurfaceVariant = Color(0xFF6EE7B7)
                )
            } else {
                lightColorScheme(
                    primary = EmeraldPrimary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFD1FAE5),
                    onPrimaryContainer = Color(0xFF064E3B),
                    secondary = EmeraldTertiary,
                    background = Color(0xFFF0FDF4),
                    surface = Color.White,
                    surfaceVariant = Color(0xFFE2F7EB),
                    onSurface = Color(0xFF064E3B),
                    onSurfaceVariant = Color(0xFF047857)
                )
            }
        }
        "Sunset Amber" -> {
            if (isDark) {
                darkColorScheme(
                    primary = SunsetSecondary,
                    onPrimary = Color.Black,
                    primaryContainer = Color(0xFF7C2D12),
                    onPrimaryContainer = Color(0xFFFFEDD5),
                    secondary = SunsetTertiary,
                    background = Color(0xFF140B07),
                    surface = Color(0xFF23140C),
                    surfaceVariant = Color(0xFF351F14),
                    onSurface = Color(0xFFFFF7ED),
                    onSurfaceVariant = Color(0xFFFDBA74)
                )
            } else {
                lightColorScheme(
                    primary = SunsetPrimary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFEDD5),
                    onPrimaryContainer = Color(0xFF7C2D12),
                    secondary = SunsetTertiary,
                    background = Color(0xFFFFF7ED),
                    surface = Color.White,
                    surfaceVariant = Color(0xFFFFEDE0),
                    onSurface = Color(0xFF431407),
                    onSurfaceVariant = Color(0xFF9A3412)
                )
            }
        }
        "Midnight Scholar" -> {
            if (isDark) {
                darkColorScheme(
                    primary = MidnightSecondary,
                    onPrimary = Color.Black,
                    primaryContainer = Color(0xFF581C87),
                    onPrimaryContainer = Color(0xFFF3E8FF),
                    secondary = MidnightTertiary,
                    background = Color(0xFF0A0714),
                    surface = Color(0xFF140F27),
                    surfaceVariant = Color(0xFF20183F),
                    onSurface = Color(0xFFF5F3FF),
                    onSurfaceVariant = Color(0xFFD8B4FE)
                )
            } else {
                lightColorScheme(
                    primary = MidnightPrimary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFF3E8FF),
                    onPrimaryContainer = Color(0xFF581C87),
                    secondary = MidnightTertiary,
                    background = Color(0xFFFAF5FF),
                    surface = Color.White,
                    surfaceVariant = Color(0xFFF3E8FF),
                    onSurface = Color(0xFF3B0764),
                    onSurfaceVariant = Color(0xFF7E22CE)
                )
            }
        }
        else -> { // "Claude Warm" (Default)
            if (isDark) {
                darkColorScheme(
                    primary = ClaudeTerracottaDark,
                    onPrimary = Color(0xFF1A1916),
                    primaryContainer = Color(0xFF47251A),
                    onPrimaryContainer = Color(0xFFFADCD0),
                    secondary = ClaudeSageDark,
                    onSecondary = Color(0xFF1A1916),
                    tertiary = GoldBadge,
                    background = ClaudeDarkBg,
                    onBackground = ClaudeDarkInk,
                    surface = ClaudeDarkSurface,
                    surfaceVariant = ClaudeDarkVariant,
                    onSurface = ClaudeDarkInk,
                    onSurfaceVariant = ClaudeDarkMutedInk,
                    outline = ClaudeDarkOutline,
                    outlineVariant = ClaudeDarkOutline
                )
            } else {
                lightColorScheme(
                    primary = ClaudeTerracotta,
                    onPrimary = Color.White,
                    primaryContainer = ClaudeTerracottaSoft,
                    onPrimaryContainer = ClaudeOnTerracottaSoft,
                    secondary = ClaudeSageAccent,
                    onSecondary = Color.White,
                    tertiary = GoldBadge,
                    background = ClaudePaperBg,
                    onBackground = ClaudeCharcoalInk,
                    surface = ClaudeIvorySurface,
                    surfaceVariant = ClaudeSandVariant,
                    onSurface = ClaudeCharcoalInk,
                    onSurfaceVariant = ClaudeMutedInk,
                    outline = ClaudeHairline,
                    outlineVariant = ClaudeHairline
                )
            }
        }
    }
}

@Composable
fun StudyNovaTheme(
    themePalette: String = "Claude Warm",
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = getCustomColorScheme(themePalette, darkTheme)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
