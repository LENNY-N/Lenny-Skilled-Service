package org.lenny.project.home.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_completed
import lenny.shared.generated.resources.home_confirmed
import lenny.shared.generated.resources.home_done_icon
import lenny.shared.generated.resources.home_in_progress
import lenny.shared.generated.resources.home_scheduled
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_main_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.JobStatus
import org.lenny.project.theme.*

/**
 * Horizontal 4-step stepper showing job progress.
 * Steps: Confirmed → Scheduled → In Progress → Completed
 */
@Composable
fun JobStatusStepper(
    currentStatus: JobStatus,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        JobStatus.CONFIRMED to stringResource(Res.string.home_confirmed),
        JobStatus.SCHEDULED to stringResource(Res.string.home_scheduled),
        JobStatus.IN_PROGRESS to stringResource(Res.string.home_in_progress),
        JobStatus.COMPLETED to stringResource(Res.string.home_completed)
    )

    val currentIndex = steps.indexOfFirst { it.first == currentStatus }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        steps.forEachIndexed { index, (_, label) ->
            val isDone = index <= currentIndex
            val isActive = index == currentIndex

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Leading connector line
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(if (isDone) primary else border)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    // Step circle
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDone -> primary
                                    else -> Color.Transparent
                                }
                            )
                            .then(
                                if (!isDone) Modifier.background(softSurface) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone && !isActive) {
                            Icon(
                                painterResource(Res.drawable.right_main_icon),
                                stringResource(Res.string.home_done_icon),
                                tint = surface
                            )
                        } else if (isActive) {
                            Text("●", fontSize = 10.sp, color = Color.White)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(border)
                            )
                        }
                    }

                    // Trailing connector line
                    if (index < steps.size - 1) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(if (index < currentIndex) primary else border)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                // Label
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isDone) primary else secondaryText
                )
            }
        }
    }
}
