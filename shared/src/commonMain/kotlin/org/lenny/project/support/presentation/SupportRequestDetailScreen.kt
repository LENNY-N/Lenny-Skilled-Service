package org.lenny.project.support.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lenny.project.support.presentation.components.*
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
fun SupportRequestDetailScreen(
    requestId: String,
    onBack: () -> Unit,
    viewModel: SupportRequestDetailViewModel = koinViewModel(
        key = "support-detail-$requestId", parameters = { parametersOf(requestId) }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SupportRequestDetailContent(state, viewModel::onEvent, onBack)
}

@Composable
fun SupportRequestDetailContent(
    state: SupportRequestDetailUiState,
    onEvent: (SupportRequestDetailUiEvent) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.support_detail_title),
                onBack = onBack, modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        LennyPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(SupportRequestDetailUiEvent.OnRefresh) },
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            val detail = state.detail
            when {
                state.isLoading && detail == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = primary)
                }
                state.failure != null && detail == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SupportErrorState(state.failure, { onEvent(SupportRequestDetailUiEvent.OnRefresh) })
                }
                detail != null -> LazyColumn(
                    modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (state.failure != null) {
                        item { SupportErrorState(state.failure, { onEvent(SupportRequestDetailUiEvent.OnRefresh) }) }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(supportTypeLabel(detail.type), color = text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            SupportStatusChip(detail.status)
                            Text(rememberRelativeTimeText(detail.createdAt.toString()), color = secondaryText, fontSize = 12.sp)
                        }
                    }
                    item {
                        DetailSection(stringResource(Res.string.support_detail_description_label), detail.description)
                    }
                    if (detail.bookingId != null) {
                        item {
                            val booking = state.booking
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(Res.string.support_detail_booking_label), color = secondaryText, fontSize = 12.sp)
                                when {
                                    state.isLoadingBooking && booking == null -> CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp), color = primary, strokeWidth = 2.dp
                                    )
                                    booking != null -> {
                                        Text(
                                            booking.title.ifBlank { stringResource(Res.string.support_booking_selected) },
                                            color = text, fontSize = 14.sp, fontWeight = FontWeight.Medium
                                        )
                                        if (booking.scheduledDate.isNotBlank()) {
                                            Text(booking.scheduledDate, color = secondaryText, fontSize = 12.sp)
                                        }
                                        Text(
                                            stringResource(Res.string.support_booking_status, supportBookingStatusLabel(booking.status)),
                                            color = secondaryText, fontSize = 12.sp
                                        )
                                    }
                                    else -> Text(stringResource(Res.string.support_booking_details_unavailable), color = secondaryText, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    item {
                        Surface(color = softSurface, shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DetailSection(
                                    stringResource(Res.string.support_detail_response_title),
                                    detail.resolutionOutcome?.takeIf { it.isNotBlank() }
                                        ?: stringResource(Res.string.support_detail_response_pending)
                                )
                                detail.resolvedAt?.let {
                                    Text(rememberRelativeTimeText(it.toString()), color = secondaryText, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSection(title: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(value, color = text, fontSize = 14.sp)
    }
}
