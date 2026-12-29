package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorContainerCyan = androidx.compose.ui.graphics.Color(0xFF0A2E3F)
private val ColorContainerIris = androidx.compose.ui.graphics.Color(0xFF231942)
private val ColorContainerEmerald = androidx.compose.ui.graphics.Color(0xFF0B2F27)

private val NovaDeskColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = VoidBlack,
    primaryContainer = ColorContainerCyan,
    onPrimaryContainer = CyberCyan,
    secondary = ElectricIris,
    onSecondary = TextPrimary,
    secondaryContainer = ColorContainerIris,
    onSecondaryContainer = ElectricIrisSoft,
    tertiary = AuroraEmerald,
    onTertiary = VoidBlack,
    tertiaryContainer = ColorContainerEmerald,
    onTertiaryContainer = AuroraEmeraldBright,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = GlassStroke,
    outlineVariant = GlassStrokeSubtle,
    error = NovaRose,
    onError = TextPrimary,
)

val NovaDeskShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NovaDeskColorScheme,
        typography = Typography,
        shapes = NovaDeskShapes,
        content = content,
    )
}
