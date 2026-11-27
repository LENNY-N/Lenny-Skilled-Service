package org.lenny.project.jobs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.Provider
import org.lenny.project.home.components.JobPostingFeeCard
import org.lenny.project.jobs.components.DefaultMarketplaceSkeleton
import org.lenny.project.jobs.presentation.*
import org.lenny.project.providers.components.ProviderProfileSkeleton
import org.lenny.project.providers.presentation.ProviderDetailsUiState
import org.lenny.project.providers.presentation.ProviderDetailsUiEvent
import org.lenny.project.providers.presentation.ProviderDetailsViewModel
import org.lenny.project.utils.TopBar
import kotlin.math.roundToLong

@Composable
internal fun LoadProvider(
    providerId: String,
    onBack: () -> Unit,
    fullProfile: Boolean = false,
    content: @Composable (Provider, ProviderDetailsUiState, (ProviderDetailsUiEvent) -> Unit) -> Unit
) {
    val viewModel = koinViewModel<ProviderDetailsViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(providerId, viewModel) {
        viewModel.onEvent(ProviderDetailsUiEvent.Load(providerId))
    }
    val provider = state.provider
    when {
        provider != null -> content(provider, state, viewModel::onEvent)
        fullProfile && state.isLoading -> Scaffold(
            modifier = Modifier.statusBarsPadding(),
            containerColor = org.lenny.project.theme.background,
            topBar = { TopBar(title = stringResource(Res.string.public_provider_profile_title), onBack = onBack) }
        ) { padding -> ProviderProfileSkeleton(Modifier.padding(padding)) }
        else -> MarketplacePage(
            stringResource(if (fullProfile) Res.string.public_provider_profile_title else Res.string.jobs_service_provider),
            onBack
        ) {
            MarketplaceLoadState(state.isLoading, state.failed) { viewModel.onEvent(ProviderDetailsUiEvent.Retry) }
        }
    }
}

@Composable
internal fun PostingFeeScreen(
    requestId: String,
    onBack: () -> Unit,
    onPublished: (String) -> Unit,
    viewModel: PostingViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var checkoutFailed by remember { mutableStateOf(false) }
    val handlePublished by rememberUpdatedState(onPublished)
    LaunchedEffect(requestId, viewModel) {
        viewModel.onEvent(PostingUiEvent.Open(requestId))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(PostingUiEvent.Refresh)
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PostingEffect.Published -> handlePublished(effect.requestId)
                is PostingEffect.OpenCheckout -> {
                    checkoutFailed = runCatching { uriHandler.openUri(effect.url) }.isFailure
                }
                is PostingEffect.DraftCreated -> Unit
            }
        }
    }
    MarketplacePage(stringResource(Res.string.home_job_posting_fee), onBack) {
        state.fee?.let { fee ->
            JobPostingFeeCard(currency = fee.currency, displayAmount = fee.amount.roundToLong().toString())
            val feeStatus = when (fee.status) {
                "PAID", "VERIFIED" -> Res.string.marketplace_payment_paid
                "PROCESSING" -> Res.string.marketplace_payment_pending
                "FAILED" -> Res.string.marketplace_payment_failed
                else -> if (state.paymentStarted) Res.string.marketplace_payment_pending else Res.string.marketplace_payment_due
            }
            Text(stringResource(feeStatus))
            if (state.request?.status == "AWAITING_POSTING_FEE" &&
                fee.status !in setOf("PAID", "VERIFIED") &&
                (state.checkoutUrl != null || !state.paymentStarted && fee.status != "PROCESSING")
            ) {
                Button(onClick = { viewModel.onEvent(PostingUiEvent.Pay) }, enabled = !state.isWorking) {
                    Text(stringResource(if (state.checkoutUrl == null) Res.string.marketplace_pay_fee else Res.string.marketplace_open_checkout))
                }
            }
        }
        if (checkoutFailed) Text(stringResource(Res.string.marketplace_action_failed), color = MaterialTheme.colorScheme.error)
        PostingFeedback(state)
        OutlinedButton(onClick = { viewModel.onEvent(PostingUiEvent.Refresh) }, enabled = !state.isWorking) {
            Text(stringResource(Res.string.marketplace_refresh_status))
        }
    }
}

@Composable
internal fun PostingFeedback(state: PostingUiState) {
    if (state.isWorking) CircularProgressIndicator(Modifier.size(28.dp))
    state.error?.let {
        Text(
            stringResource(when (it) {
                PostingError.PHOTO_UPLOAD_FAILED -> Res.string.request_upload_failed
                PostingError.INVALID_REQUEST -> Res.string.marketplace_invalid_request
                PostingError.PAYMENT_UNAVAILABLE -> Res.string.marketplace_payment_unavailable
                PostingError.ACTION_FAILED -> Res.string.marketplace_action_failed
            }),
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
internal fun MarketplacePage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = { TopBar(title = title, onBack = onBack) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start,
            content = content
        )
    }
}

@Composable
internal fun MarketplaceLoadState(
    loading: Boolean,
    failed: Boolean,
    loadingContent: @Composable () -> Unit = { DefaultMarketplaceSkeleton() },
    onRetry: () -> Unit
) {
    when {
        loading -> loadingContent()
        failed -> {
            Text(stringResource(Res.string.marketplace_action_failed), color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onRetry) { Text(stringResource(Res.string.marketplace_retry)) }
        }
        else -> Text(stringResource(Res.string.jobs_list_missing))
    }
}

@Composable
internal fun bookingDayLabel(day: String): String = when (day.uppercase()) {
    "MONDAY" -> stringResource(Res.string.marketplace_monday)
    "TUESDAY" -> stringResource(Res.string.marketplace_tuesday)
    "WEDNESDAY" -> stringResource(Res.string.marketplace_wednesday)
    "THURSDAY" -> stringResource(Res.string.marketplace_thursday)
    "FRIDAY" -> stringResource(Res.string.marketplace_friday)
    "SATURDAY" -> stringResource(Res.string.marketplace_saturday)
    "SUNDAY" -> stringResource(Res.string.marketplace_sunday)
    else -> day
}
