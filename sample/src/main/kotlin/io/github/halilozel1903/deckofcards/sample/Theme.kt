package io.github.halilozel1903.deckofcards.sample

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colours of the felt; the table looks the same in light and dark mode. */
object Felt {
    val top = Color(0xFF13764B)
    val bottom = Color(0xFF0A4F31)
    val line = Color(0x33FFFFFF)
    val text = Color(0xFFF4F1E8)
    val muted = Color(0xB3F4F1E8)
    val gold = Color(0xFFF2C14E)
    val win = Color(0xFF9BE7A6)
    val lose = Color(0xFFFFB4A9)
    val back = Color(0xFFB3261E)
    val backDark = Color(0xFF7A1712)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D6B44),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB4F1CC),
    onPrimaryContainer = Color(0xFF002112),
    secondary = Color(0xFFA0262B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD7),
    onSecondaryContainer = Color(0xFF410005),
    background = Color(0xFFF7F8F4),
    onBackground = Color(0xFF191C1A),
    surface = Color(0xFFF7F8F4),
    onSurface = Color(0xFF191C1A),
    surfaceVariant = Color(0xFFE2E8E1),
    onSurfaceVariant = Color(0xFF424943),
    surfaceContainer = Color(0xFFECEFEA),
    outline = Color(0xFF727972),
    outlineVariant = Color(0xFFC2C9C1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF98D5B1),
    onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF005233),
    onPrimaryContainer = Color(0xFFB4F1CC),
    secondary = Color(0xFFFFB3AD),
    onSecondary = Color(0xFF68000F),
    secondaryContainer = Color(0xFF8A1520),
    onSecondaryContainer = Color(0xFFFFDAD7),
    background = Color(0xFF111412),
    onBackground = Color(0xFFE1E3DE),
    surface = Color(0xFF111412),
    onSurface = Color(0xFFE1E3DE),
    surfaceVariant = Color(0xFF2A302B),
    onSurfaceVariant = Color(0xFFC2C9C1),
    surfaceContainer = Color(0xFF1D201E),
    outline = Color(0xFF8C938B),
    outlineVariant = Color(0xFF424943),
)

@Composable
fun BlackjackTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
