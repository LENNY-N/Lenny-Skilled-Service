package org.lenny.project.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.noto_sans_ethiopic_bold
import lenny.shared.generated.resources.noto_sans_ethiopic_regular
import lenny.shared.generated.resources.roboto_bold
import lenny.shared.generated.resources.roboto_medium
import lenny.shared.generated.resources.roboto_regular
import org.jetbrains.compose.resources.Font
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.LocalResourceLocale

@Composable
internal fun lennyTypography(): Typography {
    val fontFamily = if (LocalResourceLocale.current == AppLanguage.AMHARIC) {
        FontFamily(
            Font(Res.font.noto_sans_ethiopic_regular, FontWeight.Normal),
            Font(Res.font.noto_sans_ethiopic_bold, FontWeight.Bold)
        )
    } else {
        FontFamily(
            Font(Res.font.roboto_regular, FontWeight.Normal),
            Font(Res.font.roboto_medium, FontWeight.Medium),
            Font(Res.font.roboto_bold, FontWeight.Bold)
        )
    }
    // Preserve Material 3's existing metrics; only replace the font family.
    val defaults = Typography()
    return Typography(
        displayLarge = defaults.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = defaults.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = defaults.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = defaults.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = defaults.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = defaults.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = defaults.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = defaults.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = defaults.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = defaults.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = defaults.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = defaults.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = defaults.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = defaults.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = defaults.labelSmall.copy(fontFamily = fontFamily)
    )
}
