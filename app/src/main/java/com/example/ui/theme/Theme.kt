package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArrivalOfDoomColorScheme =
  darkColorScheme(
    primary = AntiqueGold,
    onPrimary = ObsidianVoid,
    primaryContainer = ObsidianGoldOutline,
    onPrimaryContainer = AntiqueGoldSoft,
    secondary = PolishedSilver,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = PolishedSilver,
    tertiary = StatusActiveEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = PolishedSilver,
    surface = ObsidianSurface,
    onSurface = PolishedSilver,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = BrushedSilverMuted,
    outline = ObsidianOutline,
    outlineVariant = ObsidianGoldOutline,
  )

@Composable
fun ArrivalOfDoomTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ArrivalOfDoomColorScheme,
    typography = ArrivalOfDoomTypography,
    content = content,
  )
}
