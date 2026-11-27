package org.lenny.project.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import org.lenny.project.theme.domain.AppTheme

@Immutable
data class LennyColors(
    val primary: Color,
    val primaryDark: Color,
    val background: Color,
    val surface: Color,
    val splashSurface: Color,
    val darkerSurface: Color,
    val softSurface: Color,
    val doubleSoftSurface: Color,
    val text: Color,
    val secondaryText: Color,
    val softTextGray: Color,
    val textBlack: Color,
    val textGray: Color,
    val border: Color,
    val errorRed: Color,
    val lightRed: Color,
    val tealTint: Color,
    val lightGreen: Color,
    val lightGrey: Color,
    val starYellow: Color,
    val brown: Color,
    val black1: Color
)

val MainLightColors = LennyColors(
    primary = Color(0xFF0D5C58),
    primaryDark = Color(0xFF064D48),
    background = Color(0xFFFAF9F6),
    surface = Color.White,
    splashSurface = Color(0xFFFAF9F8),
    darkerSurface = Color(0xFFF4F3F0),
    softSurface = Color(0xFFF3F3F1),
    doubleSoftSurface = Color(0xFFECFDF5),
    text = Color(0xFF202322),
    secondaryText = Color(0xFF68758A),
    softTextGray = Color(0xFF78716C),
    textBlack = Color.Black,
    textGray = Color.Gray,
    border = Color(0xFFE9ECE9),
    errorRed = Color(0xFFD93036),
    lightRed = Color(0xFFFFEFED),
    tealTint = Color(0xFFE4F5F2),
    lightGreen = Color(0xFFA7F3D0),
    lightGrey = Color(0xFFEFEEEB),
    starYellow = Color(0xFFF5B544),
    brown = Color(0xFF6B4C14),
    black1 = Color(0xFF202322)
)

val AltLightColors = LennyColors(
    primary = Color(0xFF2B4570),
    primaryDark = Color(0xFF1E3254),
    background = Color(0xFFF6F8FB),
    surface = Color.White,
    splashSurface = Color(0xFFF4F7FA),
    darkerSurface = Color(0xFFEDF1F7),
    softSurface = Color(0xFFE8EEF5),
    doubleSoftSurface = Color(0xFFE6ECF8),
    text = Color(0xFF1B2432),
    secondaryText = Color(0xFF5B6B82),
    softTextGray = Color(0xFF6E7B8B),
    textBlack = Color(0xFF111827),
    textGray = Color(0xFF6B7280),
    border = Color(0xFFDCE3EE),
    errorRed = Color(0xFFD93036),
    lightRed = Color(0xFFFFEFED),
    tealTint = Color(0xFFE3EAF8),
    lightGreen = Color(0xFFC7D7F5),
    lightGrey = Color(0xFFE5EAF2),
    starYellow = Color(0xFFF5B544),
    brown = Color(0xFF6B4C14),
    black1 = Color(0xFF1B2432)
)

val DarkColors = LennyColors(
    primary = Color(0xFF1F7A74),
    primaryDark = Color(0xFF165E59),
    background = Color(0xFF121514),
    surface = Color(0xFF1B1F1E),
    splashSurface = Color(0xFF121514),
    darkerSurface = Color(0xFF161918),
    softSurface = Color(0xFF242928),
    doubleSoftSurface = Color(0xFF142422),
    text = Color(0xFFF5F5F4),
    secondaryText = Color(0xFFA1ABA8),
    softTextGray = Color(0xFF8D9694),
    textBlack = Color.White,
    textGray = Color(0xFF9CA3AF),
    border = Color(0xFF2C3331),
    errorRed = Color(0xFFF87171),
    lightRed = Color(0xFF3B181A),
    tealTint = Color(0xFF162B29),
    lightGreen = Color(0xFF1D403C),
    lightGrey = Color(0xFF2B3130),
    starYellow = Color(0xFFFBBF24),
    brown = Color(0xFFF59E0B),
    black1 = Color(0xFFF5F5F4)
)

fun paletteFor(theme: AppTheme, systemInDarkTheme: Boolean = false): LennyColors = when (theme) {
    AppTheme.SYSTEM -> if (systemInDarkTheme) DarkColors else MainLightColors
    AppTheme.LIGHT_MAIN -> MainLightColors
    AppTheme.LIGHT_ALT -> AltLightColors
    AppTheme.DARK -> DarkColors
}

internal val LocalLennyColors = compositionLocalOf { MainLightColors }

object LennyTheme {
    val colors: LennyColors
        @Composable get() = LocalLennyColors.current
}

@Composable
fun LennyTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (theme) {
        AppTheme.SYSTEM -> systemDark
        AppTheme.DARK -> true
        AppTheme.LIGHT_MAIN, AppTheme.LIGHT_ALT -> false
    }
    val colors = paletteFor(theme, systemDark)
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            primaryContainer = colors.tealTint,
            onPrimaryContainer = colors.text,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.softSurface,
            onSurfaceVariant = colors.secondaryText,
            outline = colors.border,
            error = colors.errorRed,
            onError = Color(0xFF2B0B0D)
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            primaryContainer = colors.tealTint,
            onPrimaryContainer = colors.primaryDark,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.softSurface,
            onSurfaceVariant = colors.secondaryText,
            outline = colors.border,
            error = colors.errorRed,
            onError = Color.White
        )
    }

    ProvidePlatformSystemBars(isDark = isDark)

    val density = LocalDensity.current
    // Enlarge app text by 15% independently of system text scaling.
    CompositionLocalProvider(
        LocalLennyColors provides colors,
        LocalDensity provides Density(density = density.density, fontScale = 1.15f)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = lennyTypography(),
            content = content
        )
    }
}
