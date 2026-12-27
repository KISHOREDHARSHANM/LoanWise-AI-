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
import androidx.compose.ui.unit.dp

@Immutable
data class FintechColors(
    val riskLow: Color,
    val riskLowBg: Color,
    val riskModerate: Color,
    val riskModerateBg: Color,
    val riskElevated: Color,
    val riskElevatedBg: Color,
    val seriesLogReg: Color,
    val seriesDecTree: Color,
    val hairlineBorder: Color,
    val bannerBg: Color,
    val bannerBorder: Color,
    val heroOverlay: Color
)

private val LightFintechColors = FintechColors(
    riskLow = RiskLow,
    riskLowBg = RiskLowBg,
    riskModerate = RiskModerate,
    riskModerateBg = RiskModerateBg,
    riskElevated = RiskElevated,
    riskElevatedBg = RiskElevatedBg,
    seriesLogReg = SeriesLogReg,
    seriesDecTree = SeriesDecTree,
    hairlineBorder = BorderLight,
    bannerBg = Color(0xFFEFF5FB),
    bannerBorder = Color(0xFFCBD8EA),
    heroOverlay = DeepNavy
)

private val DarkFintechColors = FintechColors(
    riskLow = RiskLowDark,
    riskLowBg = RiskLowDarkBg,
    riskModerate = RiskModerateDark,
    riskModerateBg = RiskModerateDarkBg,
    riskElevated = RiskElevatedDark,
    riskElevatedBg = RiskElevatedDarkBg,
    seriesLogReg = SeriesLogRegDark,
    seriesDecTree = SeriesDecTreeDark,
    hairlineBorder = BorderDark,
    bannerBg = Color(0xFF122640),
    bannerBorder = Color(0xFF28466B),
    heroOverlay = Color(0xFF0A1B31)
)

val LocalFintechColors = staticCompositionLocalOf { LightFintechColors }

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = NavyTintContainer,
    onPrimaryContainer = DeepNavy,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = TealContainerSoft,
    onSecondaryContainer = TealDeep,
    tertiary = TealDeep,
    onTertiary = Color.White,
    background = CanvasLight,
    onBackground = CharcoalPrimary,
    surface = SurfaceWhite,
    onSurface = CharcoalPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = CharcoalSecondary,
    outline = BorderStrong,
    outlineVariant = BorderLight,
    error = RiskElevated,
    onError = Color.White,
    errorContainer = RiskElevatedBg,
    onErrorContainer = RiskElevated
)

private val DarkColorScheme = darkColorScheme(
    primary = TealBright,
    onPrimary = DeepNavy,
    primaryContainer = NavyMuted,
    onPrimaryContainer = TextDarkPrimary,
    secondary = TealBright,
    onSecondary = DeepNavy,
    secondaryContainer = RiskLowDarkBg,
    onSecondaryContainer = RiskLowDark,
    tertiary = SeriesLogRegDark,
    onTertiary = DeepNavy,
    background = CanvasDark,
    onBackground = TextDarkPrimary,
    surface = SurfaceDark,
    onSurface = TextDarkPrimary,
    surfaceVariant = SurfaceDarkElevated,
    onSurfaceVariant = TextDarkSecondary,
    outline = Color(0xFF39557A),
    outlineVariant = BorderDark,
    error = RiskElevatedDark,
    onError = Color(0xFF2B0909),
    errorContainer = RiskElevatedDarkBg,
    onErrorContainer = RiskElevatedDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LoanWiseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val fintechColors = if (darkTheme) DarkFintechColors else LightFintechColors

    CompositionLocalProvider(LocalFintechColors provides fintechColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object LoanWiseTokens {
    val fintechColors: FintechColors
        @Composable get() = LocalFintechColors.current
}
