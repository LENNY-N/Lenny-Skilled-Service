package org.lenny.project.jobs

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon_2
import lenny.shared.generated.resources.right_main_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.theme.*

@Composable
fun JobConfirmationScreen(
    jobTitle: String,
    isInvitation: Boolean = true,
    onTrackJob: () -> Unit,
    onPostAnother: () -> Unit
) {
    val heading = if (isInvitation) "Invitation Sent!" else "Job Posted!"
    val subHeading = if (isInvitation)
        "Your invitation has been sent to the provider. You'll be notified when they respond."
    else
        "Your job has been posted. Matching providers will reach out with proposals."

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Spacer(Modifier.weight(1f))

        // Success icon
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.right_main_icon),
                "done",
                tint = primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = heading,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = text,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = subHeading,
            fontSize = 14.sp,
            color = secondaryText,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(10.dp))

        // Job title badge
        Surface(
            color = softSurface,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = jobTitle,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
        }

        Spacer(Modifier.weight(1f))

        // What happens next section
        Surface(
            color = surface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "What Happens Next?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                val steps = if (isInvitation) {
                    listOf(
                        "1" to "Provider reviews your invitation and service details",
                        "2" to "Provider accepts and confirms the appointment",
                        "3" to "Job begins and you release payment on completion"
                    )
                } else {
                    listOf(
                        "1" to "Providers see your job posting and submit proposals",
                        "2" to "Review proposals and select your preferred provider",
                        "3" to "Job begins and you release payment on completion"
                    )
                }

                steps.forEach { (step, description) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = step,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = description,
                            fontSize = 13.sp,
                            color = secondaryText,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Action buttons
        JobPrimaryButton(
            title = "Track Job Status",
            onClick = onTrackJob
        )

        Spacer(Modifier.height(10.dp))

        TextButton(
            onClick = onPostAnother,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isInvitation) "Browse More Providers" else "Post Another Job",
                fontSize = 14.sp,
                color = primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
