package org.lenny.project.home

import org.lenny.project.utils.localizedOptionLabel
import org.lenny.project.language.presentation.LanguageSelectorViewModel
import org.lenny.project.language.presentation.LanguageSelectorUiEvent
import org.lenny.project.language.presentation.LanguageSelectorDialog
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_search
import lenny.shared.generated.resources.home_search_available_jobs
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
import lenny.shared.generated.resources.customer_home_title
import lenny.shared.generated.resources.customer_home_profile_failed
import lenny.shared.generated.resources.customer_home_retry
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.components.HomeTopAppBar
import org.lenny.project.home.presentation.providerhome.*
import org.lenny.project.home.components.ProviderHomeHeader
import org.lenny.project.home.components.ProviderJobCard
import org.lenny.project.theme.*
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.jobs.MarketplaceLoadState
import org.lenny.project.jobs.components.JobRequestCardSkeleton
import org.lenny.project.jobs.components.ProviderJobRequestCard
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.isPendingInvitation
import org.lenny.project.jobs.presentation.JobsUiState
import org.lenny.project.utils.components.LennyPullToRefreshBox
import lenny.shared.generated.resources.*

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
    viewModel: ProviderHomeViewModel = koinViewModel(),
    languageViewModel: LanguageSelectorViewModel = koinViewModel(),
    jobsState: JobsUiState? = null,
    onOpenRequest: (JobRequest) -> Unit = {},
    onRetryJobs: () -> Unit = {},
    onRefreshJobs: () -> Unit = onRetryJobs,
    onNotificationsClick: () -> Unit = {},
    hasUnreadNotifications: Boolean = false,
    onVerificationClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val languageState by languageViewModel.uiState.collectAsStateWithLifecycle()
    LanguageSelectorDialog(languageState, languageViewModel::onEvent)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = background,
        topBar = {
            HomeTopAppBar(
                title = stringResource(Res.string.customer_home_title),
                language = languageState.language.language.accountCode,
                hasNotifications = hasUnreadNotifications,
                onLanguageClick = {
                    languageViewModel.onEvent(LanguageSelectorUiEvent.Open)
                },
                onNotificationClick = onNotificationsClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            // Header bar
            ProviderHomeHeader(
                providerName = state.header.fullName.orEmpty(),
                district = state.header.district.orEmpty(),
                onChangeDistrict = { onEvent(ProviderHomeUiEvent.ChangeDistrictClicked) },
                isLoading = state.isLoadingProfile
            )
            if (state.profileLoadFailed) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        stringResource(Res.string.customer_home_profile_failed),
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(
                        onClick = { onEvent(ProviderHomeUiEvent.RetryProfile) },
                        enabled = !state.isLoadingProfile
                    ) {
                        Text(stringResource(Res.string.customer_home_retry))
                    }
                }
            }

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
                            contentDescription = stringResource(Res.string.home_search),
                            tint = Color.Unspecified,
                            modifier = Modifier.size(26.dp)
                        )

                        Text(
                            text = if (state.searchQuery.isEmpty()) stringResource(Res.string.home_search_available_jobs) else state.searchQuery,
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
                    val tabs = listOf("Job Posts", "Invites")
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
                                    text = localizedOptionLabel(tabTitle),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) primary else secondaryText
                                )

                                val pendingInvitations = jobsState?.jobs?.count { it.isPendingInvitation } ?: 0
                                if (tabTitle == "Invites" && pendingInvitations > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tealTint)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = pendingInvitations.toString(),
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
            LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing || (jobsState?.isRefreshing == true),
                onRefresh = {
                    onEvent(ProviderHomeUiEvent.Refresh)
                    onRefreshJobs()
                },
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                when (state.selectedTab) {
                    0, 1 -> {
                        val tab = if (state.selectedTab == 0) JobsTab.POSTED else JobsTab.INVITED
                        val baseRequests = jobsState?.jobs.orEmpty().filter { it.kind == tab }
                        val requests = if (tab == JobsTab.POSTED && state.header.serviceCategoryNames.isNotEmpty()) {
                            baseRequests.filter { it.category.trim().lowercase() in state.header.serviceCategoryNames }
                        } else {
                            baseRequests
                        }
                        when {
                            jobsState?.isLoading == true -> items(3) {
                                JobRequestCardSkeleton()
                            }
                            jobsState?.loadFailed == true -> item {
                                MarketplaceLoadState(loading = false, failed = true, onRetry = onRetryJobs)
                            }
                            tab == JobsTab.POSTED && jobsState?.verificationRequirement != null -> item {
                                org.lenny.project.jobs.components.JobsVerificationNotice(
                                    jobsState.verificationRequirement, onVerificationClick
                                )
                            }
                            requests.isEmpty() -> item {
                                Text(stringResource(if (tab == JobsTab.POSTED) {
                                    Res.string.jobs_list_provider_posted_empty
                                } else Res.string.jobs_list_provider_invited_empty))
                            }
                            else -> items(requests, key = { it.id }) { request ->
                                ProviderJobRequestCard(
                                    job = request,
                                    onClick = { onOpenRequest(request) },
                                    customer = jobsState?.customers?.get(CustomerProfileTarget(request.id, request.invitationId))
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(40.dp)) }
            }
            }
        }
    }
}
