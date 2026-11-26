package org.lenny.project.customers.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.customers.components.*
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.LocalResourceLocale
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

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
    Scaffold(
        modifier = modifier.statusBarsPadding(), containerColor = background,
        topBar = { TopBar(stringResource(Res.string.customer_profile_title), onBack) }
    ) { padding ->
        val profile = state.profile
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.failed || profile == null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(Res.string.customer_profile_unavailable), color = secondaryText)
                TextButton(onClick = { onEvent(CustomerProfileUiEvent.Retry) }) {
                    Text(stringResource(Res.string.jobs_list_retry))
                }
            }
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = surface) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        val name = profile.fullName.ifBlank { stringResource(Res.string.jobs_customer) }
                        CustomerAvatar(state, name, 92.dp)
                        Text(name, color = text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(profile.generalArea.ifBlank { stringResource(Res.string.jobs_list_not_specified) }, color = secondaryText)
                        CustomerRating(profile)
                        if (state.photoFailed) TextButton(onClick = { onEvent(CustomerProfileUiEvent.RetryPhoto) }) {
                            Text(stringResource(Res.string.customer_photo_retry))
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = surface) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(Res.string.customer_profile_area), color = text, fontWeight = FontWeight.SemiBold)
                        val district = if (LocalResourceLocale.current == AppLanguage.AMHARIC)
                            profile.districtNameAm?.takeIf { it.isNotBlank() } ?: profile.districtName else profile.districtName
                        val area = listOfNotNull(district, profile.city).filter { it.isNotBlank() }.distinct().joinToString(", ")
                        Text(area.ifBlank { profile.generalArea.ifBlank { stringResource(Res.string.jobs_list_not_specified) } }, color = secondaryText)
                        HorizontalDivider(color = border)
                        Text(stringResource(Res.string.customer_profile_reviews, profile.reviewCount), color = secondaryText)
                    }
                }
            }
        }
    }
}
