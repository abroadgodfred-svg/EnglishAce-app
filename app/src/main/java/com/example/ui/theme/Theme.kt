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
    primary = OxfordIndigo,
    onPrimary = OnOxfordIndigo,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = OnIndigoContainer,
    secondary = EmeraldTeal,
    onSecondary = OnEmeraldTeal,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = AmberGold,
    onTertiary = OnAmberGold,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = WarmPaper,
    onBackground = InkCharcoal,
    surface = WarmPaper,
    onSurface = InkCharcoal,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = CardIvory,
    surfaceContainerLow = ColorTokens.WarmPaperElevated,
    surfaceContainer = SoftParchment,
    surfaceContainerHigh = ColorTokens.WarmPaperHigh,
    outline = ParchmentOutline,
    outlineVariant = ColorTokens.ParchmentSubtle,
    error = CrimsonError,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = MidnightIndigo,
    onPrimary = OnMidnightIndigo,
    primaryContainer = MidnightIndigoContainer,
    onPrimaryContainer = OnMidnightIndigoContainer,
    secondary = TealGlow,
    onSecondary = OnTealGlow,
    secondaryContainer = TealDarkContainer,
    onSecondaryContainer = OnTealDarkContainer,
    tertiary = GoldWarm,
    onTertiary = OnGoldWarm,
    tertiaryContainer = GoldDarkContainer,
    onTertiaryContainer = OnGoldDarkContainer,
    background = DeepInkBg,
    onBackground = SoftCreamText,
    surface = DeepInkSurface,
    onSurface = SoftCreamText,
    surfaceVariant = DeepInkCard,
    onSurfaceVariant = SlateMutedText,
    surfaceContainerLowest = DeepInkBg,
    surfaceContainerLow = DeepInkSurface,
    surfaceContainer = DeepInkCard,
    surfaceContainerHigh = ColorTokens.DeepInkElevated,
    outline = DarkOutline,
    outlineVariant = ColorTokens.DarkOutlineSubtle
)

private object ColorTokens {
    val WarmPaperElevated = androidx.compose.ui.graphics.Color(0xFFF6F2EA)
    val WarmPaperHigh = androidx.compose.ui.graphics.Color(0xFFEBE4D7)
    val ParchmentSubtle = androidx.compose.ui.graphics.Color(0xFFE5DDD0)
    val DeepInkElevated = androidx.compose.ui.graphics.Color(0xFF23304C)
    val DarkOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF253047)
}

val EnglishAceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EnglishAceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EnglishAceTypography,
        shapes = EnglishAceShapes,
        content = content
    )
}
