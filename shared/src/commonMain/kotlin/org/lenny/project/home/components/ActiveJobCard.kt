package org.lenny.project.home.components

import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_clock_icon
import lenny.shared.generated.resources.home_forward_icon
import lenny.shared.generated.resources.home_human_icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.time_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.CustomerJob
import org.lenny.project.theme.lightGrey
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray


@Composable
fun ActiveJobCard(
    job: CustomerJob,
    onClick: () -> Unit
) {
    JobCard(
        modifier = Modifier.clickable(onClick = onClick)
    ) {

        Row(
            modifier = Modifier.background(color = job.color, RoundedCornerShape(50)).padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = localizedOptionLabel(job.status),
                fontSize = 8.sp,
                color = primary
            )

        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    job.title,
                    fontSize = 14.sp,
                    color = text,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.person_icon),
                        stringResource(Res.string.home_human_icon),
                        tint = primary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        "${job.provider}",
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Row(
                        modifier = Modifier.background(
                            color = lightGrey,
                            RoundedCornerShape(10.dp)
                        ).padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${job.trade}",
                            fontSize = 8.sp,
                            color = secondaryText
                        )
                    }
                }

                Row(
                    modifier = Modifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.time_icon),
                        stringResource(Res.string.home_clock_icon),
                        tint = secondaryText


                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        job.schedule,
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }


            }
            Icon(
                painter = painterResource(Res.drawable.dropdown_icon),
                stringResource(Res.string.home_forward_icon),
                modifier = Modifier.rotate(270f)
            )
        }
    }
}
