package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NovaThemeTokens(
    val isAero: Boolean,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val headerTitle: Color,
    val headerSubtitle: Color,
    val cardFill: Color,
    val cardFillElevated: Color,
    val cardBorderTop: Color,
    val cardBorderBottom: Color,
    val topGlossTop: Color,
    val topGlossMid: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val subTileBg: Color,
    val subTileBorder: Color,
    val inputFocusedBg: Color,
    val inputUnfocusedBg: Color,
    val inputUnfocusedBorder: Color,
    val dockGradient: List<Color>,
    val dockBorderTop: Color,
    val searchOrbTop: Color,
    val drawerGridSurface: Color,
    val drawerGridBorder: Color,
    val overlayScrim: Color,
    val sheetContainer: Color,
    val dropdownContainer: Color,
    val buttonOnAccent: Color,
    val switchUncheckedTrack: Color,
    val switchUncheckedBorder: Color,
    val launchBurstVeil: Color,
    val outlinedBtnBg: Color,
    val iconRim: Color,
    val badgeBg: Color,
    val cardAccentBorderDefault: Color,
)

private val CosmicTokens = NovaThemeTokens(
    isAero = false,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textTertiary = TextTertiary,
    headerTitle = TextPrimary,
    headerSubtitle = TextSecondary,
    cardFill = GlassFill,
    cardFillElevated = GlassFillElevated,
    cardBorderTop = Color(0x3DFFFFFF),
    cardBorderBottom = Color(0x14FFFFFF),
    topGlossTop = Color(0x14FFFFFF),
    topGlossMid = Color(0x05FFFFFF),
    chipBg = Color(0x88101A33),
    chipBorder = Color(0x28FFFFFF),
    subTileBg = Color(0x14FFFFFF),
    subTileBorder = Color(0x18FFFFFF),
    inputFocusedBg = Color(0xAA0B1429),
    inputUnfocusedBg = Color(0x780B1429),
    inputUnfocusedBorder = Color(0x28FFFFFF),
    dockGradient = listOf(Color(0xDC111B33), Color(0xEA0A1020)),
    dockBorderTop = Color(0x45FFFFFF),
    searchOrbTop = Color(0xFF38BDF8),
    drawerGridSurface = Color.Transparent,
    drawerGridBorder = Color.Transparent,
    overlayScrim = Color(0xB803060E),
    sheetContainer = Color(0xF00B1222),
    dropdownContainer = ObsidianSurfaceHigh,
    buttonOnAccent = VoidBlack,
    switchUncheckedTrack = Color(0xFF1E293B),
    switchUncheckedBorder = Color(0x44FFFFFF),
    launchBurstVeil = Color(0xFF050A18),
    outlinedBtnBg = Color(0x550F172A),
    iconRim = Color(0x38FFFFFF),
    badgeBg = Color(0xE80F172A),
    cardAccentBorderDefault = Color(0x2AFFFFFF),
)

private val AeroTokens = NovaThemeTokens(
    isAero = true,
    textPrimary = AeroTextPrimary,
    textSecondary = AeroTextSecondary,
    textTertiary = AeroTextTertiary,
    headerTitle = Color.White,
    headerSubtitle = Color(0xE6FFFFFF),
    cardFill = AeroGlassFill,
    cardFillElevated = AeroSurfaceHigh,
    cardBorderTop = Color(0xEEFFFFFF),
    cardBorderBottom = Color(0x8838BDF8),
    topGlossTop = AeroGlossTop,
    topGlossMid = AeroGlossMid,
    chipBg = Color(0xD8FFFFFF),
    chipBorder = Color(0xEBFFFFFF),
    subTileBg = Color(0xC8EBF8FF),
    subTileBorder = Color(0xD9FFFFFF),
    inputFocusedBg = Color(0xECFFFFFF),
    inputUnfocusedBg = Color(0xD2FFFFFF),
    inputUnfocusedBorder = Color(0xE6FFFFFF),
    dockGradient = listOf(Color(0xE8FFFFFF), Color(0xD2D8F3FF), Color(0xD8B8ECFF)),
    dockBorderTop = Color.White,
    searchOrbTop = Color(0xFF7DD3FC),
    drawerGridSurface = Color(0x9CFFFFFF),
    drawerGridBorder = Color(0xD9FFFFFF),
    overlayScrim = Color(0x88086FA8),
    sheetContainer = AeroSurface,
    dropdownContainer = AeroSurfaceHigh,
    buttonOnAccent = Color.White,
    switchUncheckedTrack = Color(0x99B6D9EE),
    switchUncheckedBorder = Color.White,
    launchBurstVeil = Color(0xFFD8F3FF),
    outlinedBtnBg = Color(0xD8EBF8FF),
    iconRim = Color(0xEBFFFFFF),
    badgeBg = Color.White,
    cardAccentBorderDefault = Color(0xD9FFFFFF),
)

private val LocalNovaTokens = staticCompositionLocalOf { CosmicTokens }

object NovaTheme {
    val tokens: NovaThemeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalNovaTokens.current
}

private val ContainerCyan = Color(0xFF0E2A47)
private val ContainerIris = Color(0xFF231942)
private val ContainerEmerald = Color(0xFF0B2F2B)

private val CosmicColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = VoidBlack,
    primaryContainer = ContainerCyan,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricIris,
    onSecondary = VoidBlack,
    secondaryContainer = ContainerIris,
    onSecondaryContainer = TextPrimary,
    tertiary = AuroraEmerald,
    onTertiary = VoidBlack,
    tertiaryContainer = ContainerEmerald,
    onTertiaryContainer = TextPrimary,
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
    onError = VoidBlack,
)

private val ContainerSky = Color(0xFFD4F1FF)
private val ContainerAqua = Color(0xFFC8F0F8)
private val ContainerMeadow = Color(0xFFD1F7E3)

private val AeroColorScheme = lightColorScheme(
    primary = AeroCyan,
    onPrimary = Color.White,
    primaryContainer = ContainerSky,
    onPrimaryContainer = AeroTextPrimary,
    secondary = AeroAqua,
    onSecondary = Color.White,
    secondaryContainer = ContainerAqua,
    onSecondaryContainer = AeroTextPrimary,
    tertiary = AeroEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ContainerMeadow,
    onTertiaryContainer = AeroTextPrimary,
    background = AeroSkyBase,
    onBackground = AeroTextPrimary,
    surface = AeroSurface,
    onSurface = AeroTextPrimary,
    surfaceVariant = AeroSurfaceHigh,
    onSurfaceVariant = AeroTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AeroSkyBase,
    surfaceContainer = AeroSurface,
    surfaceContainerHigh = AeroSurfaceHigh,
    surfaceContainerHighest = Color.White,
    outline = AeroGlassStroke,
    outlineVariant = AeroGlassStrokeSubtle,
    error = AeroRose,
    onError = Color.White,
)

val NovaDeskShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(38.dp),
)

@Composable
fun MyApplicationTheme(
    isAero: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = if (isAero) AeroTokens else CosmicTokens
    val scheme = if (isAero) AeroColorScheme else CosmicColorScheme
    CompositionLocalProvider(LocalNovaTokens provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = NovaDeskShapes,
            content = content,
        )
    }
}
