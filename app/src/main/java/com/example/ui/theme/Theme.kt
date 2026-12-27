package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

data class BroadcastColors(
    val live: Color = SignalCoral,
    val liveContainer: Color = SignalCoralContainer,
    val favorite: Color = FavoriteAmber,
    val emerald: Color = SignalEmerald,
    val cyanGlow: Color = ElectricCyan,
)

val LocalBroadcastColors = staticCompositionLocalOf { BroadcastColors() }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF002733),
    primaryContainer = Color(0xFF003B4F),
    onPrimaryContainer = ElectricCyanSoft,
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF002B40),
    secondaryContainer = Color(0xFF1A2B3D),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = SignalCoral,
    onTertiary = Color.White,
    tertiaryContainer = SignalCoralContainer,
    onTertiaryContainer = Color(0xFFFFB4BE),
    background = ObsidianBg,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = SignalCoral,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = BroadcastBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = DeepCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = SignalCoral,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE4E6),
    onTertiaryContainer = Color(0xFF881337),
    background = StudioBg,
    onBackground = StudioOnSurface,
    surface = StudioSurface,
    onSurface = StudioOnSurface,
    surfaceVariant = StudioSurfaceContainer,
    onSurfaceVariant = StudioOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceContainer,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD7E0EA),
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = SignalCoral,
    onError = Color.White,
)

val DevZoftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DevZoftTvTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val broadcastColors = if (useDark) {
        BroadcastColors(
            live = SignalCoral,
            liveContainer = SignalCoralContainer,
            favorite = FavoriteAmber,
            emerald = SignalEmerald,
            cyanGlow = ElectricCyan,
        )
    } else {
        BroadcastColors(
            live = Color(0xFFE11D48),
            liveContainer = Color(0xFFFFE4E6),
            favorite = Color(0xFFD97706),
            emerald = Color(0xFF059669),
            cyanGlow = BroadcastBlue,
        )
    }

    CompositionLocalProvider(LocalBroadcastColors provides broadcastColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DevZoftTypography,
            shapes = DevZoftShapes,
            content = content,
        )
    }
}
