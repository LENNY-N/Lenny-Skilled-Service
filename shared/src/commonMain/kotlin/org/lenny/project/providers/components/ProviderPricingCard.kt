package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_etb_value
import lenny.shared.generated.resources.providers_base_diagnostic_inspection_and_initial_labor_rate
import lenny.shared.generated.resources.providers_estimated_starting_rate
import lenny.shared.generated.resources.providers_final_service_price_is_agreed_directly_with_the_provider_based_on_the_speci
import lenny.shared.generated.resources.providers_general_pricing
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_list_not_specified
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import org.lenny.project.theme.*

@Composable
fun ProviderPricingCard(
    startingRate: Int,
    description: String = stringResource(Res.string.providers_base_diagnostic_inspection_and_initial_labor_rate),
    modifier: Modifier = Modifier,
    headerIcon: DrawableResource,
    rateIcon: DrawableResource,
    infoIcon: DrawableResource
) {
    ProviderDetailCard(
        title = stringResource(Res.string.providers_general_pricing),
        icon = headerIcon,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(softSurface)
                .padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
//                Text(
//                    text = stringResource(Res.string.providers_estimated_starting_rate),
//                    fontSize = 10.sp,
//                    fontWeight = FontWeight.Medium,
//                    color = secondaryText
//                )

                Text(
                    text = if (startingRate >= 0) stringResource(Res.string.jobs_etb_value, startingRate)
                        else stringResource(Res.string.jobs_list_not_specified),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = text
                )

                Text(
                    text = description,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = secondaryText
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(rateIcon),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = primary
                )
            }
        }
ProviderInfoNotice(
            message = stringResource(Res.string.providers_final_service_price_is_agreed_directly_with_the_provider_based_on_the_speci),
            icon = infoIcon
        )
    }
}
