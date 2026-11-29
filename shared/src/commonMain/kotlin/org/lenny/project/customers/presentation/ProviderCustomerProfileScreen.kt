package org.lenny.project.customers.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.customers.components.*
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.LocalResourceLocale
import org.lenny.project.providers.components.AllReviewsSheet
import org.lenny.project.providers.components.ProviderDetailCard
import org.lenny.project.providers.components.ProviderReviewsSection
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import kotlin.math.round

@Composable
internal fun ProviderCustomerRow(
    requestId: String,
    invitationId: String?,
    fallbackName: String,
    fallbackArea: String,
    onOpen: () -> Unit
) {
    val model = koinViewModel<ProviderCustomerViewModel>(key = "job-customer-$requestId-${invitationId.orEmpty()}")
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(model, requestId, invitationId) {
        model.onEvent(CustomerProfileUiEvent.Load(CustomerProfileTarget(requestId, invitationId)))
    }
    CustomerSummaryContent(state, fallbackName, fallbackArea, onOpen, { model.onEvent(CustomerProfileUiEvent.Retry) })
}

@Composable
fun ProviderCustomerProfileScreen(
    requestId: String,
    invitationId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProviderCustomerViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, requestId, invitationId) {
        viewModel.onEvent(CustomerProfileUiEvent.Load(CustomerProfileTarget(requestId, invitationId)))
    }
    CustomerProfileContent(state, onBack, viewModel::onEvent, modifier)
}

@Composable
internal fun CustomerProfileContent(
    state: CustomerProfileUiState,
    onBack: () -> Unit,
    onEvent: (CustomerProfileUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    if (state.showAllReviews && profile != null) {
        AllReviewsSheet(
            reviews = profile.reviews,
            onDismiss = { onEvent(CustomerProfileUiEvent.DismissAllReviews) }
        )
    }

    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = { TopBar(stringResource(Res.string.customer_profile_title), onBack) }
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.failed || profile == null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(Res.string.customer_profile_unavailable), color = secondaryText)
                TextButton(onClick = { onEvent(CustomerProfileUiEvent.Retry) }) {
                    Text(stringResource(Res.string.jobs_list_retry))
                }
            }
            else -> {
                val displayName = profile.fullName.ifBlank { stringResource(Res.string.jobs_customer) }
                val district = if (LocalResourceLocale.current == AppLanguage.AMHARIC) {
                    profile.districtNameAm?.takeIf { it.isNotBlank() } ?: profile.districtName
                } else {
                    profile.districtName
                }
                val area = district?.takeIf { it.isNotBlank() } ?: profile.generalArea
                val reviewCount = profile.reviewCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val ratingValue = profile.averageRating
                    ?.let { (round(it * 10) / 10).toFloat() }
                    ?: 0f

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        CustomerProfileCard(
                            state = state,
                            profile = profile,
                            displayName = displayName,
                            areaText = area,
                            onRetryPhoto = { onEvent(CustomerProfileUiEvent.RetryPhoto) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    item {
                        ProviderDetailCard(
                            title = stringResource(Res.string.customer_profile_area),
                            icon = Res.drawable.location_icon,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = area.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryText
                            )
                        }
                    }

                    item {
                        ProviderReviewsSection(
                            rating = ratingValue,
                            reviewCount = reviewCount,
                            reviews = profile.reviews,
                            onViewAllReviews = { onEvent(CustomerProfileUiEvent.OpenAllReviews) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                            ratingCounts = profile.ratingCounts,
                            isLoading = state.reviewsLoading,
                            failed = state.reviewsFailed,
                            onRetry = { onEvent(CustomerProfileUiEvent.RetryReviews) },
                            footerNote = stringResource(Res.string.customer_reviews_note)
                        )
                    }
                }
            }
        }
    }
}
