package com.solarium.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val SolariumLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = GalleryWhite,
    secondary = MineralBrass,
    onSecondary = GalleryWhite,
    tertiary = MossLight,
    background = VellumBg,
    onBackground = BotanicalInk,
    surface = GalleryWhite,
    onSurface = BotanicalInk,
    surfaceVariant = VellumWarm,
    onSurfaceVariant = SageInk,
    outline = HairlineSage,
    error = CoralWeed,
    onError = GalleryWhite,
)

@Composable
fun SolariumTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SolariumLightColorScheme,
        typography = SolariumTypography,
        content = content,
    )
}
