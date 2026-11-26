package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.public_provider_awarded_year
import lenny.shared.generated.resources.providers_awarded_value
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
fun ProviderQualificationRow(
    qualification: org.lenny.project.providers.components.ProviderQualification,
    icon: DrawableResource,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(softSurface)
            .padding(11.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(17.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = qualification.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text,
                lineHeight = 16.sp
            )

            if (qualification.issuer.isNotBlank()) Text(
                text = qualification.issuer,
                fontSize = 10.sp,
                color = secondaryText,
                lineHeight = 14.sp
            )

            qualification.awardedYear?.let { year ->
                Text(
                    text = stringResource(Res.string.public_provider_awarded_year, year),
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }

            qualification.verifiedYear?.let { year ->
                Text(
                    text = stringResource(Res.string.providers_awarded_value, year),
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }
        }
    }
}
