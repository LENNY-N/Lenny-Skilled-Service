package org.lenny.project.home.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_etb
import lenny.shared.generated.resources.home_fee_icon
import lenny.shared.generated.resources.home_job_posting_fee
import lenny.shared.generated.resources.home_non_refundable_marketplace_fee_to_broadcast_your_request_to_vetted_technici
import lenny.shared.generated.resources.home_one_time
import lenny.shared.generated.resources.home_pay_via_telebirr_or_cbe_birr
import lenny.shared.generated.resources.home_payment_info
import lenny.shared.generated.resources.home_standard_broadcast_fee
import lenny.shared.generated.resources.marketplace_cbe_account_label
import lenny.shared.generated.resources.marketplace_cbe_account_number
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.cash_icon
import lenny.shared.generated.resources.info_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
fun JobPostingFeeCard(
    feeAmount: Int = 100,
    currency: String = stringResource(Res.string.home_etb),
    modifier: Modifier = Modifier,
    displayAmount: String = feeAmount.toString()
) {
    // Redesigned elevated card container with soft gradient and teal accent border
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        surface,
                        surface,
                        tealTint
                    )
                )
            )
            .border(
                BorderStroke(1.5.dp, primary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Header Row: Icon + Title on left, "ONE-TIME" badge on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.cash_icon),
                            contentDescription = stringResource(Res.string.home_fee_icon),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = stringResource(Res.string.home_job_posting_fee),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = text,
                        letterSpacing = (-0.3).sp
                    )
                }

                // ONE-TIME Badge
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tealTint)
                        .border(BorderStroke(1.dp, primary.copy(alpha = 0.25f)), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.home_one_time),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                        letterSpacing = 0.25.sp
                    )
                }
            }

            // Fee Summary Sub-card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(softSurface)
                    .border(BorderStroke(1.dp, border), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(Res.string.home_standard_broadcast_fee),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = currency,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = displayAmount,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = text,
                            letterSpacing = (-0.6).sp
                        )
                    }
                }
            }

            // Explanation note
            Text(
                text = stringResource(Res.string.home_non_refundable_marketplace_fee_to_broadcast_your_request_to_vetted_technici),
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = secondaryText,
                lineHeight = 17.sp
            )

            // Divider and Payment Methods notice
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                HorizontalDivider(color = border, thickness = 1.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.info_icon),
                        contentDescription = stringResource(Res.string.home_payment_info),
                        tint = secondaryText,
                        modifier = Modifier.size(14.dp)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.home_pay_via_telebirr_or_cbe_birr),
                            fontSize = 11.sp,
                            color = secondaryText
                        )

                        Text(
                            text = "${stringResource(Res.string.marketplace_cbe_account_label)}: ${stringResource(Res.string.marketplace_cbe_account_number)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                    }
                }
            }
        }
    }
}
