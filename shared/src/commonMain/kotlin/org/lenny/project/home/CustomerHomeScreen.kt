package org.lenny.project.home

import org.lenny.project.language.presentation.LanguageSelectorViewModel
import org.lenny.project.language.presentation.LanguageSelectorUiEvent
import org.lenny.project.language.presentation.LanguageSelectorDialog
import org.lenny.project.home.components.JobSection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import org.lenny.project.home.components.HomeTopAppBar
import org.lenny.project.home.components.JobCard
import org.lenny.project.theme.*
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.components.ShimmerLine
import org.lenny.project.utils.localizedServiceArea

@Composable
fun CustomerHomeScreen(
    viewModel: CustomerHomeViewModel = koinViewModel(),
    languageViewModel: LanguageSelectorViewModel = koinViewModel(),
    onNotificationsClick: () -> Unit = {},
    hasUnreadNotifications: Boolean = false,
    bottomBar: @Composable () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val languageState by languageViewModel.uiState.collectAsStateWithLifecycle()
    LanguageSelectorDialog(languageState, languageViewModel::onEvent)
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = background,
            bottomBar = bottomBar,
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
        ) { padding ->
            LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(CustomerHomeUiEvent.Refresh) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item {

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            val firstName = state.header.fullName?.trim()?.split(Regex("\\s+"))?.firstOrNull()
                                ?.takeIf { it.isNotBlank() }
                            if (state.isLoadingProfile && firstName == null) {
                                ShimmerLine(fraction = 0.55f, height = 20.dp)
                            } else {
                                Text(
                                    firstName?.let { stringResource(Res.string.customer_home_greeting_name, it) }
                                        ?: stringResource(Res.string.customer_home_greeting),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = text
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {

                                Icon(
                                    painter = painterResource(Res.drawable.main_location_icon),
                                    contentDescription = stringResource(Res.string.customer_home_location_description)
                                )
                                Spacer(Modifier.width(5.dp))
                                val location = state.header.location?.takeIf { it.isNotBlank() }
                                if (state.isLoadingProfile && location == null) {
                                    ShimmerLine(fraction = 0.42f, height = 12.dp)
                                } else {
                                    Text(
                                        location?.let { localizedServiceArea(it) }
                                            ?: stringResource(Res.string.customer_home_location_missing),
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )
                                }


                            }

                        }

                    }
                }

                if (state.profileLoadFailed) {
                    item {
                        Text(stringResource(Res.string.customer_home_profile_failed), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onEvent(CustomerHomeUiEvent.RetryProfile) }, enabled = !state.isLoadingProfile) {
                            Text(stringResource(Res.string.customer_home_retry))
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(5.dp))
                    JobSection(
                        title = stringResource(Res.string.customer_home_current_jobs),
                        right = if (state.bookedJobs.isNotEmpty()) stringResource(Res.string.customer_home_see_all) else null,
                        onRightClick = { onEvent(CustomerHomeUiEvent.SeeAllJobsClicked) }
                    )
                }

                when {
                    state.isLoadingBookedJobs && state.bookedJobs.isEmpty() -> {
                        items(2) {
                            JobCard {
                                ShimmerLine(fraction = 0.25f, height = 10.dp)
                                ShimmerLine(fraction = 0.65f, height = 16.dp)
                                ShimmerLine(fraction = 0.48f, height = 12.dp)
                                ShimmerLine(fraction = 0.55f, height = 12.dp)
                            }
                        }
                    }

                    state.bookedJobsLoadFailed && state.bookedJobs.isEmpty() -> {
                        item {
                            JobCard {
                                Text(
                                    stringResource(Res.string.customer_home_booked_jobs_failed),
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 13.sp
                                )
                                TextButton(
                                    onClick = { onEvent(CustomerHomeUiEvent.RetryBookedJobs) },
                                    enabled = !state.isLoadingBookedJobs
                                ) {
                                    Text(stringResource(Res.string.customer_home_retry))
                                }
                            }
                        }
                    }

                    state.bookedJobs.isEmpty() -> {
                        item {
                            JobCard {
                                Text(
                                    stringResource(Res.string.customer_home_current_jobs_empty),
                                    color = secondaryText,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    else -> {
                        if (state.bookedJobsLoadFailed) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stringResource(Res.string.customer_home_booked_jobs_failed),
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { onEvent(CustomerHomeUiEvent.RetryBookedJobs) },
                                        enabled = !state.isLoadingBookedJobs
                                    ) {
                                        Text(stringResource(Res.string.customer_home_retry))
                                    }
                                }
                            }
                        }
                        items(state.bookedJobs, key = { it.id ?: it.title }) { job ->
                            ActiveJobCard(job = job, onClick = { onEvent(CustomerHomeUiEvent.JobClicked(job)) })
                        }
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
                    Spacer(Modifier.height(5.dp))
                    JobSection(
                        title = stringResource(Res.string.customer_home_categories_title),
                        right = if (state.categories.size > 6) {
                            stringResource(
                                if (state.isCategoriesExpanded) Res.string.customer_home_see_less
                                else Res.string.customer_home_see_all
                            )
                        } else null,
                        onRightClick = { onEvent(CustomerHomeUiEvent.ToggleCategoriesExpanded) }
                    )
                }

                item {
                    CustomerHomeCategories(
                        categories = state.categories,
                        isLoading = state.isLoadingCategories,
                        loadFailed = state.categoriesLoadFailed,
                        onCategoryClick = { onEvent(CustomerHomeUiEvent.CategoryClicked(it)) },
                        onRetry = { onEvent(CustomerHomeUiEvent.RetryCategories) },
                        expanded = state.isCategoriesExpanded
                    )
                }
            }
            }
        }
    }

}
