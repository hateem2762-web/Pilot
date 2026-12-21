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
import com.example.core.ThemeMode

private val PilotDarkColorScheme = darkColorScheme(
    primary = PilotCyan,
    onPrimary = Color(0xFF031B24),
    primaryContainer = PilotDeepCyan,
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = PilotSky,
    onSecondary = Color(0xFF042236),
    secondaryContainer = Color(0xFF0C2A45),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = PilotAmber,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = PilotAmberContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF22334D),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = PilotCoral,
    onError = Color(0xFF31060F),
    errorContainer = PilotCoralContainer,
    onErrorContainer = Color(0xFFFECDD3)
)

private val PilotLightColorScheme = lightColorScheme(
    primary = PilotCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = PilotTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = SkyWhiteBg,
    onBackground = TextPrimaryLight,
    surface = SkyWhiteSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = SkyWhiteSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = SkyWhiteSurface,
    surfaceContainerLow = Color(0xFFF8FBFF),
    surfaceContainer = SkyWhiteSurfaceHigh,
    surfaceContainerHigh = Color(0xFFE0EBF6),
    surfaceContainerHighest = Color(0xFFD4E3F2),
    outline = SkyWhiteOutline,
    outlineVariant = Color(0xFFE1ECF5),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519)
)

val PilotShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PilotTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) PilotDarkColorScheme else PilotLightColorScheme,
        typography = PilotTypography,
        shapes = PilotShapes,
        content = content
    )
}
