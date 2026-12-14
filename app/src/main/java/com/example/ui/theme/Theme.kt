package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ShortcutAccent
import com.example.model.ThemeMode

@Immutable
data class PiDeckExtendedColors(
    val gold: Color,
    val goldSoft: Color,
    val amethyst: Color,
    val amethystSoft: Color,
    val emerald: Color,
    val sky: Color,
    val coral: Color,
    val lavender: Color,
    val heroScrimTop: Color,
    val heroScrimBottom: Color,
) {
    fun accentFor(accent: ShortcutAccent): Color = when (accent) {
        ShortcutAccent.GOLD -> gold
        ShortcutAccent.AMETHYST -> amethyst
        ShortcutAccent.EMERALD -> emerald
        ShortcutAccent.SKY -> sky
        ShortcutAccent.CORAL -> coral
        ShortcutAccent.LAVENDER -> lavender
    }
}

private val DarkExtendedColors = PiDeckExtendedColors(
    gold = PiGold,
    goldSoft = PiGoldContainer,
    amethyst = AmethystSecondary,
    amethystSoft = AmethystContainer,
    emerald = AccentEmeraldDark,
    sky = AccentSkyDark,
    coral = AccentCoralDark,
    lavender = AccentLavenderDark,
    heroScrimTop = Color(0x99120822),
    heroScrimBottom = Color(0xF20E0818),
)

private val LightExtendedColors = PiDeckExtendedColors(
    gold = AmberGoldAccent,
    goldSoft = AmberGoldContainer,
    amethyst = RoyalPlumPrimary,
    amethystSoft = RoyalPlumContainer,
    emerald = AccentEmeraldLight,
    sky = AccentSkyLight,
    coral = AccentCoralLight,
    lavender = AccentLavenderLight,
    heroScrimTop = Color(0x99241247),
    heroScrimBottom = Color(0xEB2A154C),
)

val LocalPiDeckColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = PiGold,
    onPrimary = PiGoldDarkOn,
    primaryContainer = PiGoldContainer,
    onPrimaryContainer = PiGoldBright,
    secondary = AmethystSecondary,
    onSecondary = Color(0xFF211140),
    secondaryContainer = AmethystContainer,
    onSecondaryContainer = AmethystOnContainer,
    tertiary = AccentEmeraldDark,
    onTertiary = Color(0xFF00291B),
    background = ObsidianBackground,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF2B2044),
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalPlumPrimary,
    onPrimary = Color.White,
    primaryContainer = RoyalPlumContainer,
    onPrimaryContainer = RoyalPlumOnContainer,
    secondary = AmberGoldAccent,
    onSecondary = Color.White,
    secondaryContainer = AmberGoldContainer,
    onSecondaryContainer = Color(0xFF3A2400),
    tertiary = AccentEmeraldLight,
    onTertiary = Color.White,
    background = PearlBackground,
    onBackground = TextPrimaryLight,
    surface = PearlSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = PearlSurfaceContainer,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = PearlSurface,
    surfaceContainer = PearlSurfaceContainer,
    surfaceContainerHigh = PearlSurfaceContainerHigh,
    outline = PearlOutline,
    outlineVariant = Color(0xFFE3D8F5),
)

private val PiDeckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PiDeckTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalPiDeckColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PiDeckTypography,
            shapes = PiDeckShapes,
            content = content,
        )
    }
}
