package org.lenny.project.providers.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_customer
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.public_provider_report_review
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.home.ProviderReview
import org.lenny.project.theme.*
import org.lenny.project.utils.components.shimmer
import org.lenny.project.utils.formatIsoDateForDisplay

@Composable
fun ReviewCard(
    review: ProviderReview,
    modifier: Modifier = Modifier,
    location: String? = null,
    onReportClick: (() -> Unit)? = null
) {
    val displayName = review.reviewerName.trim().ifEmpty { stringResource(Res.string.jobs_customer) }
    val displayDate = formatIsoDateForDisplay(review.date) ?: review.date
    val photoUrl = review.reviewerPhotoUrl?.trim()?.takeIf { it.isNotEmpty() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(9.dp),
        color = softSurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDCE6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUrl != null) {
                        SubcomposeAsyncImage(
                            model = providerPhotoModel(photoUrl, review.reviewerPhotoPath),
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = { Box(Modifier.fillMaxSize().shimmer()) },
                            error = { ReviewerAvatarFallback(review.reviewerName) }
                        )
                    } else {
                        ReviewerAvatarFallback(review.reviewerName)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = displayName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )

                    Text(
                        text = listOfNotNull(
                            location?.takeIf { it.isNotBlank() },
                            displayDate.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        fontSize = 10.sp,
                        color = secondaryText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "★",
                        fontSize = 12.sp,
                        color = Color(0xFFF5B544)
                    )

                    Text(
                        text = review.rating.toString(),
                        fontSize = 11.sp,
                        color = text
                    )
                }
            }

            if (review.comment.isNotBlank()) {
                Text(
                    text = "“${review.comment}”",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = text
                )
            }

            if (onReportClick != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = stringResource(Res.string.public_provider_report_review),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onReportClick)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewerAvatarFallback(reviewerName: String) {
    val initials = reviewerName
        .split(" ")
        .filter { name -> name.isNotBlank() }
        .take(2)
        .joinToString("") { name -> name.take(1).uppercase() }

    if (initials.isNotEmpty()) {
        Text(
            text = initials,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = secondaryText
        )
    } else {
        Icon(
            painter = painterResource(Res.drawable.person_icon),
            contentDescription = null,
            tint = secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }
}
