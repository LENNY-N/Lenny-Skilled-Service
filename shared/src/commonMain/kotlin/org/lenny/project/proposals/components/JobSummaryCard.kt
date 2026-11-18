package org.lenny.project.proposals.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.proposals_budget
import lenny.shared.generated.resources.proposals_open_for_proposals
import lenny.shared.generated.resources.Res


import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import org.lenny.project.theme.*

@Composable
fun JobProposalSummaryCard(
    category: String,
    title: String,
    budget: String,
    postedTime: String,
    status: String = stringResource(Res.string.proposals_open_for_proposals),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Category and status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = category,
                    modifier = Modifier.weight(1f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = secondaryText
                )

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = doubleSoftSurface,
                    border = BorderStroke(
                        1.dp,
                        lightGreen
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 11.dp,
                            vertical = 2.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF059669))
                        )

                        Text(
                            text = status,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF065F46),
                            maxLines = 1
                        )
                    }
                }
            }

            // Job title
            Text(
                text = title,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Spacer(Modifier.height(2.dp))

            HorizontalDivider(
                thickness = 1.dp,
                color = border
            )

            // Footer: Budget and time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.proposals_budget),
                        fontSize = 12.sp,
                        color = secondaryText
                    )

                    Text(
                        text = budget,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                }

                Text(
                    text = postedTime,
                    fontSize = 8.sp,
                    color = secondaryText,
                    maxLines = 1
                )
            }
        }
    }
}
