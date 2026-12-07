package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = GoldOnSecondaryContainer,
    tertiary = SlateTealTertiary,
    onTertiary = SlateTealOnTertiary,
    tertiaryContainer = SlateTealTertiaryContainer,
    onTertiaryContainer = SlateTealOnTertiaryContainer,
    background = WarmAlabasterBackground,
    onBackground = CharcoalOnSurface,
    surface = CrispSurface,
    onSurface = CharcoalOnSurface,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = MutedOnSurfaceVariant,
    outline = SoftOutline,
    outlineVariant = SoftOutlineVariant,
    error = ErrorRed,
    onError = OnErrorRed,
    errorContainer = ErrorRedContainer,
    onErrorContainer = OnErrorRedContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkPrimaryContainer,
    onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
    secondary = GoldDarkSecondary,
    onSecondary = GoldDarkOnSecondary,
    secondaryContainer = GoldDarkSecondaryContainer,
    onSecondaryContainer = GoldDarkOnSecondaryContainer,
    tertiary = SlateDarkTertiary,
    onTertiary = SlateDarkOnTertiary,
    tertiaryContainer = SlateDarkTertiaryContainer,
    onTertiaryContainer = SlateDarkOnTertiaryContainer,
    background = DeepSlateBackground,
    onBackground = IvoryOnSurface,
    surface = DeepSlateSurface,
    onSurface = IvoryOnSurface,
    surfaceVariant = DeepSlateSurfaceVariant,
    onSurfaceVariant = MistOnSurfaceVariant,
    outline = SoftOutline,
    outlineVariant = DeepSlateSurfaceVariant
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DaroLebuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
