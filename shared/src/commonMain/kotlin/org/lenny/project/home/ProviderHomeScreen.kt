package org.lenny.project.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.search_icon
import org.jetbrains.compose.resources.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.presentation.providerhome.*
import org.lenny.project.home.components.LogoutButton
import org.lenny.project.home.components.HomeBottomBar
import org.lenny.project.home.components.ProviderHomeHeader
import org.lenny.project.home.components.ProviderJobCard
import org.lenny.project.theme.*

private val mockProviderJobs = listOf(
    ActiveJob(
        id = "pjob_1",
        title = "Kitchen Sink Leak Repair",
        status = JobStatus.SCHEDULED,
        provider = Provider(
            id = "p1",
            name = "Abebe Alemayehu",
            trade = "Plumber",
            rating = 4.8f,
            reviewCount = 42,
            distanceKm = 1.2f,
            area = "Bole, Addis Ababa",
            hourlyRate = 450
        ),
        customerName = "Sara Tefera",
        customerPhone = "+251 91 123 4567",
        scheduledDate = "Oct 8",
        scheduledTime = "10:00 AM",
        agreedRate = 1000,
        estimatedHours = 2,
        address = "Bole, Addis Ababa",
        notes = "Kitchen sink leaking underneath cabinet.",
        category = "Plumbing",
        tag = "Leak Repair"
    ),
    ActiveJob(
        id = "pjob_2",
        title = "Electrical Circuit Breaker Check",
        status = JobStatus.IN_PROGRESS,
        provider = Provider(
            id = "p1",
            name = "Abebe Alemayehu",
            trade = "Plumber",
            rating = 4.8f,
            reviewCount = 42,
            distanceKm = 1.2f,
            area = "Bole, Addis Ababa",
            hourlyRate = 450
        ),
        customerName = "Dawit Tadesse",
        customerPhone = "+251 92 987 6543",
        scheduledDate = "Oct 11",
        scheduledTime = "2:30 PM",
        agreedRate = 1200,
        estimatedHours = 3,
        address = "Kazanchis, Addis Ababa",
        notes = "Main circuit breaker tripping intermittently.",
        category = "Electrical",
        tag = "Inspection"
    )
)

@Composable
fun ProviderHomeScreen(
    viewModel: ProviderHomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        containerColor = background,
        bottomBar = {
            Column {
                LogoutButton(
                    onClick = { onEvent(ProviderHomeUiEvent.LogoutClicked) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    enabled = state.navigation != ProviderHomeNavigation.Logout
                )
                HomeBottomBar()
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header bar
            ProviderHomeHeader(
                providerName = state.providerName,
                district = state.district,
                onChangeDistrict = { onEvent(ProviderHomeUiEvent.ChangeDistrictClicked) }
            )

            // Search Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, border),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.search_icon),
                            contentDescription = "Search",
                            tint = secondaryText,
                            modifier = Modifier.size(16.dp)
                        )

                        Text(
                            text = if (state.searchQuery.isEmpty()) "Search available jobs..." else state.searchQuery,
                            fontSize = 14.sp,
                            color = if (state.searchQuery.isEmpty()) secondaryText else text
                        )
                    }
                }
            }

            // Segmented Navigation Tabs
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = softSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf("Current Jobs", "Recommended", "Invites")
                    tabs.forEachIndexed { index, tabTitle ->
                        val isSelected = state.selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) surface else Color.Transparent)
                                .clickable { onEvent(ProviderHomeUiEvent.TabSelected(index)) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tabTitle,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) primary else secondaryText
                                )

                                if (tabTitle == "Invites") {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tealTint)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "2",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tab Panels
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.selectedTab) {
                    0 -> {
                        items(mockProviderJobs, key = { it.title }) { job ->
                            ProviderJobCard(
                                job = job,
                                onViewDetails = { onEvent(ProviderHomeUiEvent.JobClicked(job)) }
                            )
                        }
                    }

                    1 -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, border),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Nearby Plumbing Requests",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = text
                                    )
                                    Text(
                                        text = "3 new jobs broadcast in Bole within 3 km of your location.",
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, border),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Direct Invitations (2 Pending)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = text
                                    )
                                    Text(
                                        text = "Customers have invited you directly to review their service requests.",
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }
}
