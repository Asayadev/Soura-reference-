package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = SanctuaryNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6F4),
    onPrimaryContainer = SanctuaryNavy,
    secondary = SanctuaryTeal,
    onSecondary = Color.White,
    secondaryContainer = SanctuaryTealLight,
    onSecondaryContainer = Color(0xFF063D3D),
    tertiary = SanctuaryGold,
    onTertiary = Color.White,
    tertiaryContainer = SanctuaryGoldContainer,
    onTertiaryContainer = Color(0xFF4D2E00),
    background = ParchmentBg,
    onBackground = InkPrimary,
    surface = ParchmentSurface,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = ParchmentOutline,
    outlineVariant = Color(0xFFEBE6DC),
    error = DangerCrimson,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = Color(0xFF193C4D),
    onPrimaryContainer = Color(0xFFC5F0F7),
    secondary = NightSecondary,
    onSecondary = Color(0xFF062C24),
    secondaryContainer = Color(0xFF134237),
    onSecondaryContainer = Color(0xFFB7F0E1),
    tertiary = NightGold,
    onTertiary = Color(0xFF3A2500),
    tertiaryContainer = NightGoldContainer,
    onTertiaryContainer = Color(0xFFFFE29E),
    background = NightBg,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightTextSecondary,
    outline = NightOutline,
    outlineVariant = Color(0xFF20354D),
    error = Color(0xFFFF7B7B),
    onError = Color(0xFF3E0000)
)

val SouraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SouraReferenceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SouraTypography,
        shapes = SouraShapes,
        content = content
    )
}
