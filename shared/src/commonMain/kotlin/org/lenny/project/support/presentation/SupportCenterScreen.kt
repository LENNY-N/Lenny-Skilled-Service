package org.lenny.project.support.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.add_icon
import lenny.shared.generated.resources.support_center_title
import lenny.shared.generated.resources.support_empty_filtered_subtitle
import lenny.shared.generated.resources.support_empty_subtitle
import lenny.shared.generated.resources.support_empty_title
import lenny.shared.generated.resources.support_filter_active
import lenny.shared.generated.resources.support_filter_all
import lenny.shared.generated.resources.support_filter_resolved
import lenny.shared.generated.resources.support_new_request
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.support.presentation.components.SupportErrorState
import org.lenny.project.support.presentation.components.SupportRequestCard
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox

@Composable
fun SupportCenterScreen(
    onBack: () -> Unit,
    onCreateRequest: () -> Unit,
    onRequestClick: (String) -> Unit,
    viewModel: SupportCenterViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SupportCenterContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onCreateRequest = onCreateRequest,
        onRequestClick = onRequestClick
    )
}

@Composable
fun SupportCenterContent(
    state: SupportCenterUiState,
    onEvent: (SupportCenterUiEvent) -> Unit,
    onBack: () -> Unit,
    onCreateRequest: () -> Unit,
    onRequestClick: (String) -> Unit
) {
    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.support_center_title),
                onBack = onBack,
                modifier = Modifier.statusBarsPadding()
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateRequest,
                containerColor = primary,
                contentColor = Color.White,
                icon = {
                    Icon(
                        painter = painterResource(Res.drawable.add_icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                text = { Text(stringResource(Res.string.support_new_request)) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupportListFilter.entries.forEach { filter ->
                    val selected = state.selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onEvent(SupportCenterUiEvent.OnFilterSelected(filter)) },
                        label = {
                            Text(
                                text = when (filter) {
                                    SupportListFilter.ALL -> stringResource(Res.string.support_filter_all)
                                    SupportListFilter.ACTIVE -> stringResource(Res.string.support_filter_active)
                                    SupportListFilter.RESOLVED -> stringResource(Res.string.support_filter_resolved)
                                },
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tealTint,
                            selectedLabelColor = primary,
                            containerColor = surface,
                            labelColor = secondaryText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = border,
                            selectedBorderColor = primary
                        )
                    )
                }
            }

            if (state.failure != null && state.requests.isNotEmpty()) {
                SupportErrorState(
                    failure = state.failure,
                    onRetry = { onEvent(SupportCenterUiEvent.OnRefresh) }
                )
            }

            LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(SupportCenterUiEvent.OnRefresh) },
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.isLoading && state.requests.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = primary)
                        }
                    }
                    state.failure != null && state.requests.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            SupportErrorState(
                                failure = state.failure,
                                onRetry = { onEvent(SupportCenterUiEvent.OnRefresh) }
                            )
                        }
                    }
                    state.filteredRequests.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (state.requests.isEmpty()) {
                                    stringResource(Res.string.support_empty_title)
                                } else {
                                    stringResource(Res.string.support_empty_filtered_subtitle)
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = text,
                                textAlign = TextAlign.Center
                            )
                            if (state.requests.isEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(Res.string.support_empty_subtitle),
                                    fontSize = 14.sp,
                                    color = secondaryText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 16.dp,
                                end = 16.dp,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.filteredRequests, key = { it.id }) { item ->
                                SupportRequestCard(
                                    request = item,
                                    onClick = { onRequestClick(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
