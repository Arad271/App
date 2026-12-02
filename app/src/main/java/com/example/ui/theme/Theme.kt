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
data class ExtendedPurpleColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val scanError: Color,
    val scanErrorContainer: Color,
    val heroGlowStart: Color,
    val heroGlowEnd: Color,
    val chartBarStart: Color,
    val chartBarEnd: Color
)

private val DarkExtendedColors = ExtendedPurpleColors(
    success = ScanSuccessDark,
    successContainer = ScanSuccessContainerDark,
    warning = ScanDuplicateDark,
    warningContainer = ScanDuplicateContainerDark,
    scanError = ScanErrorDark,
    scanErrorContainer = ScanErrorContainerDark,
    heroGlowStart = Color(0xFF5B21B6),
    heroGlowEnd = Color(0xFF171029),
    chartBarStart = Color(0xFFC084FC),
    chartBarEnd = Color(0xFF7E22CE)
)

private val LightExtendedColors = ExtendedPurpleColors(
    success = ScanSuccessLight,
    successContainer = ScanSuccessContainerLight,
    warning = ScanDuplicateLight,
    warningContainer = ScanDuplicateContainerLight,
    scanError = ScanErrorLight,
    scanErrorContainer = ScanErrorContainerLight,
    heroGlowStart = Color(0xFF7E22CE),
    heroGlowEnd = Color(0xFF4C1D95),
    chartBarStart = Color(0xFF9333EA),
    chartBarEnd = Color(0xFF581C87)
)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

private val PurpleDarkColorScheme = darkColorScheme(
    primary = AmethystPrimary,
    onPrimary = AmethystOnPrimary,
    primaryContainer = AmethystPrimaryContainer,
    onPrimaryContainer = AmethystOnPrimaryContainer,
    secondary = OrchidSecondary,
    onSecondary = OrchidOnSecondary,
    secondaryContainer = OrchidSecondaryContainer,
    onSecondaryContainer = OrchidOnSecondaryContainer,
    tertiary = FuchsiaTertiary,
    onTertiary = FuchsiaOnTertiary,
    tertiaryContainer = FuchsiaTertiaryContainer,
    onTertiaryContainer = FuchsiaOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ScanErrorDark,
    onError = Color(0xFF2B040D),
    errorContainer = ScanErrorContainerDark,
    onErrorContainer = Color(0xFFFFD9E0)
)

private val PurpleLightColorScheme = lightColorScheme(
    primary = RoyalPrimary,
    onPrimary = RoyalOnPrimary,
    primaryContainer = RoyalPrimaryContainer,
    onPrimaryContainer = RoyalOnPrimaryContainer,
    secondary = LavenderSecondary,
    onSecondary = LavenderOnSecondary,
    secondaryContainer = LavenderSecondaryContainer,
    onSecondaryContainer = LavenderOnSecondaryContainer,
    tertiary = MagentaTertiary,
    onTertiary = MagentaOnTertiary,
    tertiaryContainer = MagentaTertiaryContainer,
    onTertiaryContainer = MagentaOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ScanErrorLight,
    onError = Color.White,
    errorContainer = ScanErrorContainerLight,
    onErrorContainer = Color(0xFF4C0519)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HozoorNegarTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PurpleDarkColorScheme else PurpleLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalExtendedColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
