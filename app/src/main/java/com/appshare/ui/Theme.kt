package com.appshare.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Light = lightColorScheme(
    primary = Color(0xFF0F6E5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEFE5),
    onPrimaryContainer = Color(0xFF00201A),
    secondaryContainer = Color(0xFFDCEDE8),
    onSecondaryContainer = Color(0xFF06201A),
    background = Color(0xFFF3F6F5),
    onBackground = Color(0xFF17302A),
    surface = Color(0xFFF3F6F5),
    onSurface = Color(0xFF17302A),
    onSurfaceVariant = Color(0xFF5E706B),
    surfaceContainerLowest = Color.White,
    surfaceContainer = Color(0xFFEAF0EE),
    surfaceContainerHigh = Color(0xFFE3EAE8),
    surfaceContainerHighest = Color(0xFFDAE3E0),
    outlineVariant = Color(0xFFC9D6D2),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FD8BD),
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF0F4F43),
    onPrimaryContainer = Color(0xFFCDEFE5),
    secondaryContainer = Color(0xFF203B35),
    onSecondaryContainer = Color(0xFFDCEDE8),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE5E2),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE5E2),
    onSurfaceVariant = Color(0xFF9DB0AA),
    surfaceContainerLowest = Color(0xFF16201D),
    surfaceContainer = Color(0xFF1A2522),
    surfaceContainerHigh = Color(0xFF212D2A),
    surfaceContainerHighest = Color(0xFF2A3733),
    outlineVariant = Color(0xFF34443F),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    )
}

/** A fixed teal palette, so the app looks the same on every phone. */
@Composable
fun AppShareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        content = content,
    )
}
