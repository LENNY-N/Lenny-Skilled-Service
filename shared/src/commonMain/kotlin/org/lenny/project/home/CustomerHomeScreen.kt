package org.lenny.project.home

import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.carpenting_icon
import lenny.shared.generated.resources.cleaning_icon
import lenny.shared.generated.resources.electrician_icon
import lenny.shared.generated.resources.painting_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.plumbing_icon
import org.lenny.project.home.components.JobCard
import org.lenny.project.home.components.JobIcon
import org.lenny.project.home.components.JobPill
import org.lenny.project.home.components.JobSection



import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.find_provider_icon
import lenny.shared.generated.resources.home_icon
import lenny.shared.generated.resources.job_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.notification_icon
import lenny.shared.generated.resources.post_job_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.components.ActiveJobCard
import org.lenny.project.home.components.HomeActionCard
import org.lenny.project.home.components.HomeBottomBar
import org.lenny.project.home.components.HomeTopAppBar
import org.lenny.project.theme.*

private val exampleJobs = listOf(
    CustomerJob(
        id="",
        "Kitchen Sink Repair",
        "Abebe Alemayehu",
        "Plumber",
        "Scheduled",
        "Oct 8 • 10:00 AM"
    ),
    CustomerJob(
        id="",
        "Electrical Circuit Breaker Check",
        "Dawit Tadesse",
        "Electrician",
        "In Progress",
        "Oct 11 • 2:30 PM",
        true
    )
)

@Composable
fun CustomerHomeScreen(
    onPostJob: () -> Unit,
    onFindProvider: () -> Unit,
    onJobClick: (CustomerJob) -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {

    var location="Bole, Addis Ababa "
    Scaffold(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        containerColor = background,
        bottomBar = { HomeBottomBar() }
    ) { padding ->
        Column(   modifier = Modifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeTopAppBar(
                    title = "Home",
                    language = "EN",
                    hasNotifications = true,
                    onLanguageClick = {
                        // Open language selector
                    },
                    onNotificationClick = {
                        // Navigate to notifications
                    }
                )
            }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Hello, Dawit",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )

                        Spacer(Modifier.height(4.dp))

                        Row(modifier=Modifier,
                            verticalAlignment = Alignment.CenterVertically
                            ){


                            Icon(
                                painter= painterResource(Res.drawable.main_location_icon), "locationion icon"
                            )
                            Spacer(modifier=Modifier.width(5.dp))
                            Text(
                                location,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                            Spacer(modifier=Modifier.width(5.dp))
                            Icon(
                                painterResource(Res.drawable.dropdown_icon),
                                "drop down icon"
                            )

                        }

                    }

                }
            }

            item {
                Spacer(Modifier.height(5.dp))
                JobSection(
                    "Current Jobs",
                    right = "See All"
                )
            }

            items(exampleJobs.size) { index ->
                ActiveJobCard(exampleJobs[index]) {
                    onJobClick(exampleJobs[index])
                }
            }

            item {
                Spacer(Modifier.height(5.dp))
                JobSection(
                    "What do you need help with?"
                )
            }

            item {
                HomeActionCard(
                    icon = Res.drawable.find_provider_icon,
                    title = "Find a Provider",
                    description = "Browse verified trade specialists directly in your area.",
                    action = "Explore →",
                    onClick = onFindProvider
                )
            }

            item {
                HomeActionCard(
                    icon = Res.drawable.post_job_icon,
                    title = "Post a Job",
                    description = "Describe requirements and get structured bids quickly.",
                    action = "Start post →",
                    onClick = onPostJob
                )
            }

            item {
                val categories = listOf(
                    "Plumbing" to Res.drawable.plumbing_icon,
                    "Electrical" to Res.drawable.electrician_icon,
                    "Cleaning" to Res.drawable.cleaning_icon,
                    "Painting" to Res.drawable.painting_icon,
                    "Carpentry" to Res.drawable.carpenting_icon
                )

                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    categories.chunked(3).forEach { row ->
                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (label, icon) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(
                                            RoundedCornerShape(12.dp)
                                        )
                                        .background(surface)
                                        .clickable {
                                            onCategoryClick(label)
                                        }
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(
                                                RoundedCornerShape(9.dp)
                                            )
                                            .background(softSurface),
                                        contentAlignment =
                                            Alignment.Center
                                    ) {
                                        JobIcon(icon, size = 19)
                                    }

                                    Text(
                                        label,
                                        fontSize = 10.sp,
                                        color = text
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    }
}
