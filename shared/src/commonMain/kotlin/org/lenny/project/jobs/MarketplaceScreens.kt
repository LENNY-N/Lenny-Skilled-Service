package org.lenny.project.jobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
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
    onPayClick: (amount: Double, currency: String) -> Unit,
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
                is PostingEffect.DraftCreated, PostingEffect.TransferCompleted -> Unit
            }
        }
    }
    PostingEligibilityDialog(state) { viewModel.onEvent(PostingUiEvent.DismissEligibilityDialog) }
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.home_job_posting_fee), onBack = onBack) }
    ) { padding ->
        LennyPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(PostingUiEvent.PullRefresh) },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.Start
            ) {
                state.fee?.let { fee ->
                    JobPostingFeeCard(currency = fee.currency, displayAmount = fee.amount.roundToLong().toString())
                    val feeStatus = when (fee.status) {
                        "PAID", "VERIFIED", "SUCCESSFUL" -> Res.string.marketplace_payment_paid
                        "PROCESSING", "PENDING" -> Res.string.marketplace_payment_pending
                        "FAILED" -> Res.string.marketplace_payment_failed
                        else -> if (state.paymentStarted) Res.string.marketplace_payment_pending else Res.string.marketplace_payment_due
                    }
                    Text(
                        stringResource(feeStatus),
                        color = if (fee.status == "FAILED") errorRed else secondaryText
                    )
                    if (fee.status == "FAILED") {
                        state.paymentFailureReason?.let { reason ->
                            Text(reason, color = errorRed, fontSize = 13.sp)
                        }
                    }
                    if (state.request?.status == "AWAITING_POSTING_FEE" &&
                        fee.status !in setOf("PAID", "VERIFIED", "SUCCESSFUL") &&
                        (state.checkoutUrl != null || !state.paymentStarted && fee.status !in setOf("PROCESSING", "PENDING"))
                    ) {
                        Button(
                            onClick = { onPayClick(fee.amount, fee.currency) },
                            enabled = !state.isWorking,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            if (state.isWorking) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(stringResource(Res.string.marketplace_pay_fee), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (checkoutFailed) Text(stringResource(Res.string.marketplace_action_failed), color = MaterialTheme.colorScheme.error)
                PostingFeedback(state)
            }
        }
    }
}

@Composable
internal fun PostingFeeTransferScreen(
    requestId: String,
    amount: Double,
    currency: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: PostingViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val handleDone by rememberUpdatedState(onDone)
    val displayAmount = (amount.roundToLong().takeIf { it > 0 } ?: 200L).toString()
    val displayCurrency = currency.ifBlank { stringResource(Res.string.home_etb) }

    val initialBankAccount = stringResource(Res.string.marketplace_cbe_account_number)
    LaunchedEffect(requestId, viewModel) {
        viewModel.onEvent(PostingUiEvent.InitializeBankAccount(initialBankAccount))
        viewModel.onEvent(PostingUiEvent.Open(requestId))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PostingEffect.TransferCompleted, is PostingEffect.Published -> handleDone()
                is PostingEffect.DraftCreated, is PostingEffect.OpenCheckout -> Unit
            }
        }
    }

    PostingEligibilityDialog(state) { viewModel.onEvent(PostingUiEvent.DismissEligibilityDialog) }
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.marketplace_transfer_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.marketplace_transfer_instruction, displayAmount, displayCurrency),
                color = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = surface,
                border = BorderStroke(1.dp, border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.marketplace_cbe_account_label),
                        color = primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(Res.string.marketplace_cbe_account_name),
                        color = text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.bankAccount,
                        onValueChange = { viewModel.onEvent(PostingUiEvent.BankAccountChanged(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isWorking && state.verificationStatus != "PENDING",
                        singleLine = true,
                        isError = state.bankAccountError,
                        label = { Text(stringResource(Res.string.marketplace_bank_account)) }
                    )
                    if (state.bankAccountError) {
                        Text(stringResource(Res.string.marketplace_bank_account_invalid), color = errorRed)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.marketplace_ft_instruction),
                    color = text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                OutlinedTextField(
                    value = state.ftNumber,
                    onValueChange = { viewModel.onEvent(PostingUiEvent.FtNumberChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.isWorking && state.verificationStatus != "PENDING",
                    isError = state.ftError,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.marketplace_ft_placeholder),
                            color = secondaryText
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = border,
                        errorBorderColor = errorRed,
                        focusedTextColor = text,
                        unfocusedTextColor = text,
                        focusedContainerColor = surface,
                        unfocusedContainerColor = surface
                    )
                )
                if (state.ftError) {
                    Text(
                        text = stringResource(Res.string.marketplace_ft_required),
                        color = errorRed,
                        fontSize = 12.sp
                    )
                }
            }

            when (state.verificationStatus) {
                "PENDING" -> Text(stringResource(Res.string.marketplace_payment_pending), color = secondaryText)
                "FAILED" -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Res.string.marketplace_payment_failed), color = errorRed)
                    state.paymentFailureReason?.let { reason ->
                        Text(reason, color = errorRed, fontSize = 13.sp)
                    }
                }
                "SUCCESSFUL" -> Text(stringResource(Res.string.marketplace_payment_paid), color = primary)
            }
            if (state.verificationStatus in setOf("PENDING", "SUCCESSFUL")) {
                TextButton(
                    onClick = { viewModel.onEvent(PostingUiEvent.Refresh) },
                    enabled = !state.isWorking
                ) { Text(stringResource(Res.string.marketplace_refresh_status)) }
            }
            PostingFeedback(state)

            Button(
                onClick = { viewModel.onEvent(PostingUiEvent.SubmitFtNumber(requestId)) },
                enabled = !state.isWorking && state.verificationStatus !in setOf("PENDING", "SUCCESSFUL"),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                if (state.isWorking) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.marketplace_verify_payment), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun PostingEligibilityDialog(state: PostingUiState, onDismiss: () -> Unit) {
    if (state.error == PostingError.CUSTOMER_NOT_ELIGIBLE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(Res.string.marketplace_posting_ineligible_title)) },
            text = { Text(stringResource(Res.string.marketplace_posting_ineligible_body)) },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.marketplace_invitation_ineligible_confirm))
                }
            }
        )
    }
}

@Composable
internal fun PostingFeedback(state: PostingUiState) {
    state.error?.let {
        if (it == PostingError.CUSTOMER_NOT_ELIGIBLE) return
        val fallback = stringResource(when (it) {
            PostingError.PHOTO_UPLOAD_FAILED -> Res.string.request_upload_failed
            PostingError.INVALID_REQUEST -> Res.string.marketplace_invalid_request
            PostingError.PAYMENT_UNAVAILABLE -> Res.string.marketplace_payment_unavailable
            PostingError.ACTION_FAILED -> Res.string.marketplace_action_failed
            PostingError.CUSTOMER_NOT_ELIGIBLE -> Res.string.marketplace_posting_ineligible_body
        })
        val message = state.errorDetail?.takeIf(String::isNotBlank)?.let { detail ->
            if (it == PostingError.ACTION_FAILED) detail else "$fallback\n$detail"
        } ?: fallback
        Text(message, color = MaterialTheme.colorScheme.error)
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
