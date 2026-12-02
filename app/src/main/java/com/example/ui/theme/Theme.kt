package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UserColorScheme = darkColorScheme(
    primary = RoyaleGold,
    onPrimary = RoyaleBgDark,
    secondary = RoyaleEmerald,
    onSecondary = Color.White,
    background = RoyaleBgDark,
    onBackground = Color.White,
    surface = RoyaleSurfaceDark,
    onSurface = Color.White,
    surfaceVariant = RoyaleSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1)
)

private val AdminColorScheme = darkColorScheme(
    primary = AdminAmber,
    onPrimary = AdminBgDark,
    secondary = AdminIndigo,
    onSecondary = Color.White,
    background = AdminBgDark,
    onBackground = Color.White,
    surface = AdminSurfaceDark,
    onSurface = Color.White,
    surfaceVariant = AdminSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1)
)

@Composable
fun LudoUserTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UserColorScheme,
        typography = AppTypography,
        content = content
    )
}

@Composable
fun LudoAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminColorScheme,
        typography = AppTypography,
        content = content
    )
}
