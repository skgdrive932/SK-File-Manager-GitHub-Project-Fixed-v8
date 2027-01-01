package com.skkaushal.filemanager.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val navy = Color(0xFF101B2D)
val panel = Color(0xFF1A2940)
val mint = Color(0xFF69E0C0)
val dangerRed = Color(0xFFFF6B6B)

val appScheme = darkColorScheme(
    primary = mint,
    onPrimary = navy,
    background = navy,
    onBackground = Color.White,
    surface = panel,
    surfaceContainer = panel,
    surfaceContainerLow = panel,
    surfaceContainerHigh = panel,
    onSurface = Color.White,
    onSurfaceVariant = Color.LightGray
)
