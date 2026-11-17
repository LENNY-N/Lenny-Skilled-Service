package org.lenny.project.home

import org.lenny.project.utils.components.LoadingOverlay
import org.lenny.project.home.components.LogoutButton
import org.lenny.project.home.presentation.customerhome.CustomerHomeNavigation
import org.lenny.project.home.components.JobSection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.*
import org.lenny.project.home.presentation.customerhome.CustomerHomeViewModel
import org.lenny.project.home.presentation.customerhome.CustomerHomeUiEvent
import org.lenny.project.home.components.CustomerHomeCategories
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    viewModel: CustomerHomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    LoadingOverlay(
        isLoading = state.isInitialLoading,
        modifier = Modifier.fillMaxSize(),
        message = stringResource(Res.string.loading_customer_home)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = background,
            topBar = {
                HomeTopAppBar(
                    title = stringResource(Res.string.customer_home_title),
                    language = state.header.language.uppercase(),
                    hasNotifications = true,
                    onLanguageClick = {
                        // Open language selector
                    },
                    onNotificationClick = {
                        // Navigate to notifications
                    }
                )
            },
            bottomBar = {
                Column {
                    LogoutButton(
                        onClick = { onEvent(CustomerHomeUiEvent.LogoutClicked) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        enabled = state.navigation != CustomerHomeNavigation.Logout
                    )
                    HomeBottomBar()
                }
            }
        ) { padding ->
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
                                state.header.fullName?.trim()?.split(Regex("\\s+"))?.firstOrNull()
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { stringResource(Res.string.customer_home_greeting_name, it) }
                                    ?: stringResource(Res.string.customer_home_greeting),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = text
                            )

                            Spacer(Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {

                                Icon(
                                    painter = painterResource(Res.drawable.main_location_icon),
                                    contentDescription = stringResource(Res.string.customer_home_location_description)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    state.header.location?.takeIf { it.isNotBlank() }
                                        ?: stringResource(Res.string.customer_home_location_missing),
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    painterResource(Res.drawable.dropdown_icon),
                                    null
                                )

                            }

                        }

                    }
                }

                item {
                    if (state.isLoadingProfile) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    if (state.profileLoadFailed) {
                        Text(stringResource(Res.string.customer_home_profile_failed), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onEvent(CustomerHomeUiEvent.RetryProfile) }, enabled = !state.isLoadingProfile) {
                            Text(stringResource(Res.string.customer_home_retry))
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(5.dp))
                    JobSection(
                        stringResource(Res.string.customer_home_current_jobs),
                        right = stringResource(Res.string.customer_home_see_all)
                    )
                }

                items(exampleJobs.size) { index ->
                    ActiveJobCard(exampleJobs[index]) {
                        onEvent(CustomerHomeUiEvent.JobClicked(exampleJobs[index]))
                    }
                }

                item {
                    Spacer(Modifier.height(5.dp))
                    JobSection(
                        stringResource(Res.string.customer_home_help_title)
                    )
                }

                item {
                    HomeActionCard(
                        icon = Res.drawable.find_provider_icon,
                        title = stringResource(Res.string.customer_home_find_provider),
                        description = stringResource(Res.string.customer_home_find_description),
                        action = stringResource(Res.string.customer_home_explore),
                        onClick = { onEvent(CustomerHomeUiEvent.FindProviderClicked) }
                    )
                }

                item {
                    HomeActionCard(
                        icon = Res.drawable.post_job_icon,
                        title = stringResource(Res.string.customer_home_post_job),
                        description = stringResource(Res.string.customer_home_post_description),
                        action = stringResource(Res.string.customer_home_start_post),
                        onClick = { onEvent(CustomerHomeUiEvent.PostJobClicked) }
                    )
                }

                item {
                    CustomerHomeCategories(
                        categories = state.categories,
                        isLoading = state.isLoadingCategories,
                        loadFailed = state.categoriesLoadFailed,
                        onCategoryClick = { onEvent(CustomerHomeUiEvent.CategoryClicked(it)) },
                        onRetry = { onEvent(CustomerHomeUiEvent.RetryCategories) }
                    )
                }
            }
        }
    }

}
