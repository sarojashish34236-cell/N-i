package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class JarvisExtendedColors(
    val hudBorder: Color = ObsidianBorder,
    val hudGlowCyan: Color = ArcCyan,
    val hudGlowAmber: Color = ReactorAmber,
    val onlineGreen: Color = TacticalEmerald,
    val onlineContainer: Color = TacticalEmeraldContainer,
    val warningContainer: Color = ReactorAmberContainer,
    val warningContent: Color = ReactorAmberOnContainer,
    val mutedText: Color = MutedSlate
)

val LocalJarvisColors = staticCompositionLocalOf { JarvisExtendedColors() }

private val JarvisDarkColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = ArcCyanContainer,
    onPrimaryContainer = ArcCyanOnContainer,
    secondary = ReactorAmber,
    onSecondary = ObsidianCanvas,
    secondaryContainer = ReactorAmberContainer,
    onSecondaryContainer = ReactorAmberOnContainer,
    tertiary = TacticalEmerald,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = TacticalEmeraldContainer,
    onTertiaryContainer = IceWhite,
    background = ObsidianCanvas,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SteelBlue,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = Color(0xFF1F304D),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF16243A),
    error = AlertCoral,
    onError = ObsidianCanvas,
    errorContainer = AlertCoralContainer,
    onErrorContainer = Color(0xFFFFCDD2)
)

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalJarvisColors provides JarvisExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = JarvisDarkColorScheme,
            typography = JarvisTypography,
            shapes = JarvisShapes,
            content = content
        )
    }
}

val MaterialTheme.jarvisColors: JarvisExtendedColors
    @Composable
    get() = LocalJarvisColors.current
