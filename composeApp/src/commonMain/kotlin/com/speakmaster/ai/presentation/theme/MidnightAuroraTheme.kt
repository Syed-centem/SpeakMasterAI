package com.speakmaster.ai.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AuroraColors {
    val ObsidianBg = Color(0xFF080B12)
    val GlassCard = Color(0xFF111726)
    val GlassCardElevated = Color(0xFF161F33)
    val BorderSubtle = Color(0xFF1E293B)
    val ElectricCyan = Color(0xFF00F0FF)
    val RoyalViolet = Color(0xFF8B5CF6)
    val EmeraldMastery = Color(0xFF10B981)
    val CoralFix = Color(0xFFF43F5E)
    val AmberFiller = Color(0xFFF59E0B)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val MidnightAuroraColorScheme = darkColorScheme(
    primary = AuroraColors.ElectricCyan,
    onPrimary = AuroraColors.ObsidianBg,
    secondary = AuroraColors.RoyalViolet,
    onSecondary = Color.White,
    tertiary = AuroraColors.EmeraldMastery,
    background = AuroraColors.ObsidianBg,
    onBackground = AuroraColors.TextPrimary,
    surface = AuroraColors.GlassCard,
    onSurface = AuroraColors.TextPrimary,
    surfaceVariant = AuroraColors.GlassCardElevated,
    onSurfaceVariant = AuroraColors.TextSecondary,
    outline = AuroraColors.BorderSubtle,
    error = AuroraColors.CoralFix,
    onError = Color.White
)

@Composable
fun MidnightAuroraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MidnightAuroraColorScheme,
        content = content
    )
}
