package org.lenny.project.providers.components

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
        title = "Qualifications & Certifications",
        icon = headerIcon,
        modifier = modifier
    ) {
        if (qualifications.isEmpty()) {
            Text(
                text = "No qualifications added yet.",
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
                message = "Credentials presented by provider. Platform verification covers government ID and verified background records.",
                icon = infoIcon
            )
        }
    }
}
