
package org.lenny.project.jobs.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.right_main_icon

import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobStatus
import org.lenny.project.home.components.ActiveJobCard
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun ActiveJobScaffold(
    job: ActiveJob,
    onBack: () -> Unit,
    isCustomer: Boolean,
    onPrimaryAction: () -> Unit,
    topAppBar: String = if (isCustomer)
        "Customer Job Details" else "Provider Job Details",
    primaryLabel: String = if (isCustomer)
        "Message Provider" else "Message Customer",
    onCancelJob: () -> Unit = {},
    modifier: Modifier = Modifier,

    // Additional service details
    jobTitle: String = "Kitchen Sink Leak Repair",
    category: String = "Plumbing",
    specialization: String = "Leak Repair",
    issueDescription: String = "",
    conditions: String = "",
    landmark: String = "",

    // Optional photo and customer metadata
    personPhoto: Painter? = null,
    customerSubtitle: String = "Customer",

    // Bottom navigation callback
    onBottomNavigation: (String) -> Unit = {}
) {
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = topAppBar,
                onBack = onBack
            )
        },
        bottomBar = {
            ActiveJobBottomBar(
                isCustomer = isCustomer,
                primaryLabel = primaryLabel,
                onPrimaryAction = onPrimaryAction,
                onCancelJob = onCancelJob,
                onNavigate = onBottomNavigation
            )
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Job title and status
            item {
                ActiveJobTitleCard(
                    title = jobTitle,
                    category = category,
                    specialization = specialization,
                    status = job.status
                )
            }

            // Job progress timeline
            item {
                ActiveJobProgressCard(
                    status = job.status,
                    isCustomer = isCustomer,
                    providerName = job.provider.name
                )
            }

            // Service provider or customer
            item {
                ActiveJobSectionTitle(
                    if (isCustomer)
                        "SERVICE PROVIDER"
                    else "CUSTOMER"
                )

                Spacer(Modifier.height(6.dp))

                ActiveJobPersonCard(
                    name = if (isCustomer)
                        job.provider.name
                    else
                        job.customerName,
                    subtitle = if (isCustomer)
                        job.provider.trade
                    else
                        customerSubtitle,
                    photo = personPhoto
                )
            }

            // Agreed service details
            item {
                ActiveJobSectionTitle(
                    "AGREED SERVICE DETAILS"
                )

                Spacer(Modifier.height(6.dp))

                AgreedServiceDetailsCard(
                    job = job,
                    isCustomer = isCustomer,
                    issueDescription = issueDescription,
                    conditions = conditions
                )
            }

            // Service location
            item {
                ActiveJobSectionTitle(
                    "SERVICE LOCATION",
                    trailing = if (!isCustomer) "Unlocked" else null
                )

                Spacer(Modifier.height(6.dp))

                ActiveJobLocationCard(
                    address = job.address,
                    landmark = landmark
                )
            }

            // Existing special instructions
            if (job.notes.isNotBlank()) {
                item {
                    ActiveJobSectionTitle(
                        "SPECIAL INSTRUCTIONS"
                    )

                    Spacer(Modifier.height(6.dp))

                    ActiveJobCard {
                        Text(
                            text = job.notes,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveJobCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun ActiveJobSectionTitle(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = secondaryText
        )

        if (trailing != null) {
            IconText(
                icon = Res.drawable.password_icon,
                text = trailing,
                tint = primary,
                textColor = primary,
                fontSize = 10
            )

        }
    }
}

@Composable
private fun ActiveJobTitleCard(
    title: String,
    category: String,
    specialization: String,
    status: JobStatus
) {
    ActiveJobCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = softSurface,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "$category · $specialization",
                    modifier = Modifier.padding(
                        horizontal = 9.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }

            Spacer(Modifier.weight(1f))

            Surface(
                color = tealTint,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = when (status) {
                        JobStatus.CONFIRMED -> "Confirmed"
                        JobStatus.SCHEDULED -> "Scheduled"
                        JobStatus.IN_PROGRESS -> "In Progress"
                        JobStatus.COMPLETED -> "Completed"
                    },
                    modifier = Modifier.padding(
                        horizontal = 9.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
            }
        }

        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = text,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun ActiveJobProgressCard(
    status: JobStatus,
    isCustomer: Boolean,
    providerName: String
) {
    val statuses = listOf(
        JobStatus.CONFIRMED,
        JobStatus.SCHEDULED,
        JobStatus.IN_PROGRESS,
        JobStatus.COMPLETED
    )

    val labels = listOf(
        "Confirmed",
        "Scheduled",
        "In Progress",
        "Completed"
    )

    val currentIndex = statuses.indexOf(status)
        .coerceAtLeast(0)

    ActiveJobCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            labels.forEachIndexed { index, label ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (index <= currentIndex)
                                    primary
                                else softSurface
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (index <= currentIndex) {
                         Icon(
                             painterResource(Res.drawable.right_main_icon),
                             "done",
                             tint =surface,
                             modifier = Modifier.size(10.dp)
                         )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        secondaryText.copy(alpha = 0.45f),
                                        CircleShape
                                    )
                            )
                        }
                    }

                    Text(
                        text = label,
                        fontSize = 9.sp,
                        color = if (index <= currentIndex)
                            primary else secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                if (index < labels.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier
                            .weight(0.3f)
                            .padding(top = 11.dp),
                        color = border
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(softSurface)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(
                    Res.drawable.info_icon
                ),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = primary
            )

            val statusMessage = when (status) {
                JobStatus.CONFIRMED ->
                    if (isCustomer)
                        "Provider $providerName will confirm schedule arrival."
                    else
                        "Proposal accepted by customer. Ready to schedule arrival."

                JobStatus.SCHEDULED ->
                    "The appointment has been scheduled."

                JobStatus.IN_PROGRESS ->
                    "Service is currently in progress."

                JobStatus.COMPLETED ->
                    "The service has been completed."
            }

            Text(
                text = statusMessage,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}

@Composable
private fun ActiveJobPersonCard(
    name: String,
    subtitle: String,
    photo: Painter? = null
) {
    ActiveJobCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                if (photo != null) {
                    Image(
                        painter = photo,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = name.take(1).uppercase(),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }
    }
}

@Composable
private fun AgreedServiceDetailsCard(
    job: ActiveJob,
    isCustomer: Boolean,
    issueDescription: String,
    conditions: String
) {
    ActiveJobCard {
        if (issueDescription.isNotBlank()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Issue Description",
                    fontSize = 11.sp,
                    color = secondaryText
                )

                Text(
                    text = issueDescription,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = text
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveJobDetailTile(
                label = "Agreed Price",
                value = "ETB ${job.agreedRate}",
                highlighted = true,
                modifier = Modifier.weight(1f)
            )

            ActiveJobDetailTile(
                label = "Agreed Date",
                value = job.scheduledDate,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveJobDetailTile(
                label = "Agreed Time",
                value = job.scheduledTime,
                modifier = Modifier.weight(1f)
            )

            ActiveJobDetailTile(
                label = if (isCustomer)
                    "Expected Duration"
                else "Duration",
                value = "${job.estimatedHours} hours",
                modifier = Modifier.weight(1f)
            )
        }

        if (conditions.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(softSurface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Scope & Materials",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )

                Text(
                    text = conditions,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = text
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isCustomer)
                        tealTint else softSurface
                )
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "ⓘ",
                fontSize = 15.sp,
                color = primary
            )

            Text(
                text = if (isCustomer)
                    "Direct payment upon service completion. No upfront deposit required."
                else
                    "Labor covered. Replacement materials will be discussed with customer before purchase if needed.",
                fontSize = 10.sp,
                lineHeight = 15.sp,
                color = primary
            )
        }
    }
}

@Composable
private fun ActiveJobDetailTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(softSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = secondaryText
        )

        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) primary else text,
            maxLines = 2,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun ActiveJobLocationCard(
    address: String,
    landmark: String
) {
    ActiveJobCard {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(softSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.main_location_icon
                    ),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = address,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                Text(
                    text = "Sub-city Bole, Addis Ababa",
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }

        if (landmark.isNotBlank()) {
            Text(
                text = "Landmark: $landmark",
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(softSurface)
                    .padding(9.dp),
                fontSize = 10.sp,
                color = text
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
           Icon(
               painterResource(Res.drawable.password_icon),
               "",
               tint=secondaryText
           )
            Text(
                text = "This location is only shared between you and the confirmed service provider.",
                fontSize = 10.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}

@Composable
private fun ActiveJobBottomBar(
    isCustomer: Boolean,
    primaryLabel: String,
    onPrimaryAction: () -> Unit,
    onCancelJob: () -> Unit,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary
                )
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.message_icon
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = primaryLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            TextButton(
                onClick = onCancelJob
            ) {
                Text(
                    text = "Need to make changes? Cancel Job",
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }

        HorizontalDivider(color = border)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "Home",
                "Jobs",
                "Profile"
            ).forEach { destination ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onNavigate(destination)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = when (destination) {
                            "Home" -> "⌂"
                            "Jobs" -> "▣"
                            else -> "♙"
                        },
                        fontSize = 18.sp,
                        color = if (destination == "Jobs")
                            primary else text
                    )

                    Text(
                        text = destination,
                        fontSize = 10.sp,
                        color = if (destination == "Jobs")
                            primary else secondaryText
                    )
                }
            }
        }
    }
}
