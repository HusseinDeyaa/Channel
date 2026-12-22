package com.example.ui.theme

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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class StudioExtraColors(
    val active: Color,
    val activeContainer: Color,
    val closed: Color,
    val closedContainer: Color,
    val adult: Color,
    val adultContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val isDark: Boolean,
)

private val DarkExtraColors = StudioExtraColors(
    active = SignalEmerald,
    activeContainer = SignalEmeraldContainer,
    closed = AdultCrimsonLight,
    closedContainer = AdultCrimsonContainer,
    adult = AdultCrimsonLight,
    adultContainer = AdultCrimsonContainer,
    amber = StudioAmber,
    amberContainer = StudioAmberContainer,
    heroStart = Color(0xFF0E2A47),
    heroEnd = Color(0xFF131A2B),
    isDark = true,
)

private val LightExtraColors = StudioExtraColors(
    active = DayEmerald,
    activeContainer = DayEmeraldContainer,
    closed = DayCrimson,
    closedContainer = DayCrimsonContainer,
    adult = DayCrimson,
    adultContainer = DayCrimsonContainer,
    amber = DayAmber,
    amberContainer = DayAmberContainer,
    heroStart = Color(0xFF0369A1),
    heroEnd = Color(0xFF0E7490),
    isDark = false,
)

val LocalStudioColors = staticCompositionLocalOf { DarkExtraColors }

private val DarkColorScheme = darkColorScheme(
    primary = BroadcastCyan,
    onPrimary = Color(0xFF031926),
    primaryContainer = BroadcastCyanContainer,
    onPrimaryContainer = Color(0xFFB8EAFF),
    secondary = StudioAmber,
    onSecondary = Color(0xFF2B1A00),
    secondaryContainer = StudioAmberContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = SignalEmerald,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = AdultCrimsonLight,
    onError = Color(0xFF450A18),
    errorContainer = AdultCrimsonContainer,
    onErrorContainer = Color(0xFFFECDD3),
    background = NightBg,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightBg,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSurfaceVariant,
    surfaceContainerHighest = NightSurfaceHigh,
    outline = NightOutline,
    outlineVariant = Color(0xFF222E47),
)

private val LightColorScheme = lightColorScheme(
    primary = DayCyan,
    onPrimary = Color.White,
    primaryContainer = DayCyanContainer,
    onPrimaryContainer = Color(0xFF075985),
    secondary = DayAmber,
    onSecondary = Color.White,
    secondaryContainer = DayAmberContainer,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = DayEmerald,
    onTertiary = Color.White,
    tertiaryContainer = DayEmeraldContainer,
    onTertiaryContainer = Color(0xFF065F46),
    error = DayCrimson,
    onError = Color.White,
    errorContainer = DayCrimsonContainer,
    onErrorContainer = Color(0xFF881337),
    background = DayBg,
    onBackground = DayOnSurface,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFF),
    surfaceContainer = DaySurface,
    surfaceContainerHigh = DaySurfaceVariant,
    surfaceContainerHighest = DaySurfaceHigh,
    outline = DayOutline,
    outlineVariant = Color(0xFFDCE4F2),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(
        LocalStudioColors provides extraColors,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
