package com.mymark.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// MyMark is a dark-first app (like the reference editor): black canvas,
// warm dark surfaces, one gold accent for primary actions.
val MyMarkGold = Color(0xFFF5B301)
val MyMarkGoldSoft = Color(0xFFFFD34D)
val MyMarkBlack = Color(0xFF050505)
val MyMarkSurface = Color(0xFF171410)
val MyMarkSurfaceHigh = Color(0xFF24201A)
val MyMarkOnDark = Color(0xFFF7F2E9)
val MyMarkMuted = Color(0xFFA79E8E)
val MyMarkSelectedBorder = Color(0xFFF5B301)

private val DarkScheme = darkColorScheme(
    primary = MyMarkGold,
    onPrimary = Color.Black,
    secondary = MyMarkGoldSoft,
    background = MyMarkBlack,
    onBackground = MyMarkOnDark,
    surface = MyMarkSurface,
    onSurface = MyMarkOnDark,
    surfaceVariant = MyMarkSurfaceHigh,
    onSurfaceVariant = MyMarkMuted,
    outline = Color(0xFF3A352B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF9A6B00),
    onPrimary = Color.White,
    background = Color(0xFFFFFBF2),
    surface = Color.White,
)

@Composable
fun MyMarkTheme(
    darkTheme: Boolean = true, // dark-first by design; settings can expose this later
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
