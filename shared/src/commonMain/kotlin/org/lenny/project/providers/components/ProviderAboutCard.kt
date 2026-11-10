package org.lenny.project.providers.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.id_icon_2
import org.lenny.project.theme.secondaryText

@Composable
fun ProviderAboutCard(
    about: String,
    modifier: Modifier = Modifier
) {
  ProviderInfoCard(modifier) {
    ProviderCardHeading(
            title = "About",
            icon = Res.drawable.id_icon_2
        )

        Text(
            text = about,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            color = secondaryText
        )
    }
}
