package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_service_areas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.main_location_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.darkerSurface
import org.lenny.project.theme.secondaryText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderServiceAreasCard(
    areas: List<String>,
    coverageDescription: String,
    modifier: Modifier = Modifier
) {
  ProviderInfoCard(modifier) {
       ProviderCardHeading(
            title = stringResource(Res.string.providers_service_areas),
            icon = Res.drawable.location_icon
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            areas.forEach { area ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(darkerSurface)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
//                    Icon(
//                        painter = painterResource(Res.drawable.main_location_icon),
//                        contentDescription = null,
//                        tint = secondaryText,
//                        modifier = Modifier.size(11.dp)
//                    )

                    Text(
                        text = area,
                        fontSize = 10.sp,
                        color = secondaryText
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.info_icon),
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(14.dp)
            )

            Text(
                text = coverageDescription,
                fontSize = 10.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}
