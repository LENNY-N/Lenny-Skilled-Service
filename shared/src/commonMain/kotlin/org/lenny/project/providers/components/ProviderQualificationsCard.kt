package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_credentials_presented_by_provider_platform_verification_covers_government_i
import lenny.shared.generated.resources.providers_no_qualifications_added_yet
import lenny.shared.generated.resources.providers_qualifications_certifications
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.certificate_icon
import org.jetbrains.compose.resources.DrawableResource
import org.lenny.project.theme.secondaryText

@Composable
fun ProviderQualificationsCard(
    qualifications: List<ProviderQualification>,
    modifier: Modifier = Modifier,
    headerIcon: DrawableResource,
    infoIcon: DrawableResource
) {
  ProviderDetailCard(
        title = stringResource(Res.string.providers_qualifications_certifications),
        icon = headerIcon,
        modifier = modifier
    ) {
        if (qualifications.isEmpty()) {
            Text(
                text = stringResource(Res.string.providers_no_qualifications_added_yet),
                fontSize = 12.sp,
                color = secondaryText
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                qualifications.forEach { qualification ->
                  ProviderQualificationRow(
                        qualification = qualification,
                        icon = qualification.icon ?: Res.drawable.certificate_icon
                    )
                }
            }

          ProviderInfoNotice(
                message = stringResource(Res.string.providers_credentials_presented_by_provider_platform_verification_covers_government_i),
                icon = infoIcon
            )
        }
    }
}
