package org.lenny.project.jobs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_customer_job_details
import lenny.shared.generated.resources.jobs_list_back
import lenny.shared.generated.resources.jobs_list_missing
import lenny.shared.generated.resources.jobs_service_provider
import lenny.shared.generated.resources.jobs_untitled_service
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.jobs.components.ActiveJobScaffold
import org.lenny.project.jobs.components.JobRequestDetailsSkeleton
import org.lenny.project.jobs.presentation.CustomerBookingDetailsUiState
import org.lenny.project.jobs.presentation.CustomerBookingDetailsViewModel
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.providers.components.displayName
import org.lenny.project.theme.background
import org.lenny.project.theme.secondaryText
import org.lenny.project.utils.TopBar

@Composable
fun CustomerBookingDetailsScreen(
    bookingId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomerBookingDetailsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(bookingId, viewModel) {
        viewModel.load(bookingId)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    CustomerBookingDetailsContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::refresh,
        modifier = modifier
    )
}

@Composable
fun CustomerBookingDetailsContent(
    state: CustomerBookingDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val data = state.booking
    when {
        data != null -> {
            val providerName = state.booking.provider?.displayName()
                ?: data.activeJob.provider.name.takeIf { it.isNotBlank() }
                ?: stringResource(Res.string.jobs_service_provider)
            val displayJob = data.activeJob.copy(
                provider = data.activeJob.provider.copy(name = providerName)
            )
            ActiveJobScaffold(
                job = displayJob,
                isCustomer = true,
                onBack = onBack,
                onPrimaryAction = {},
                modifier = modifier,
                jobTitle = displayJob.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                category = data.category,
                specialization = "",
                issueDescription = data.issueDescription,
                conditions = data.conditions,
                generalArea = data.generalArea,
                landmark = "",
                durationLabel = data.durationLabel,
                avatarContent = data.provider?.let { provider ->
                    {
                        ProviderAvatar(
                            provider = provider,
                            modifier = Modifier.fillMaxSize(),
                            showInitial = true,
                            initialSize = 21.sp
                        )
                    }
                }
            )
        }

        else -> Scaffold(
            modifier = modifier.statusBarsPadding(),
            containerColor = background,
            topBar = {
                TopBar(
                    title = stringResource(Res.string.jobs_customer_job_details),
                    onBack = onBack
                )
            }
        ) { padding ->
            when {
                state.isLoading -> JobRequestDetailsSkeleton(Modifier.fillMaxSize().padding(padding))
                state.loadFailed -> JobsLoadError(onRetry, Modifier.fillMaxSize().padding(padding))
                else -> Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(Res.string.jobs_list_missing), color = secondaryText)
                    TextButton(onClick = onBack) { Text(stringResource(Res.string.jobs_list_back)) }
                }
            }
        }
    }
}
