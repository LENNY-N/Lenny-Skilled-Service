package org.lenny.project.jobs

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_no_upfront_payment_is_required_until_the_provider_accepts_and_mutually_agre
import lenny.shared.generated.resources.jobs_review_service_invitation
import lenny.shared.generated.resources.jobs_review_the_service_details_before_sending_your_request
import lenny.shared.generated.resources.jobs_send_invitation
import lenny.shared.generated.resources.jobs_sending_an_invitation_is_completely_free
import lenny.shared.generated.resources.jobs_the_provider_will_have_24_hours_to_accept_or_decline
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.jobs.presentation.ReviewInvitationUiEvent
import org.lenny.project.jobs.presentation.ReviewInvitationViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.lenny.project.jobs.presentation.InvitationError
import lenny.shared.generated.resources.info_icon
import org.jetbrains.compose.resources.pluralStringResource
import org.lenny.project.home.JobPhoto
import org.lenny.project.home.ServiceInvitation
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.jobs.components.InvitationInfoNotice
import org.lenny.project.jobs.components.InvitationMessageCard
import org.lenny.project.jobs.components.InvitationPhotoPreview
import org.lenny.project.jobs.components.InvitationServiceDetailsCard
import org.lenny.project.jobs.components.ProviderInvitationCard
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun ReviewServiceInvitationScreen(
    invitation: ServiceInvitation,
    viewModel: ReviewInvitationViewModel = koinViewModel(),
    onBack: () -> Unit,
    onSend: (ServiceInvitation) -> Unit,
    onEditRequest: () -> Unit = {},
    onViewProvider: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var previewPhoto by remember {
        mutableStateOf<JobPhoto?>(null)
    }
    LaunchedEffect(viewModel, invitation) {
        viewModel.onEvent(ReviewInvitationUiEvent.Initialize(invitation.message))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            onSend(invitation.copy(id = effect.requestId, message = effect.message))
        }
    }

    if (uiState.error == InvitationError.CUSTOMER_NOT_ELIGIBLE) {
        val dismiss = { viewModel.onEvent(ReviewInvitationUiEvent.DismissEligibilityDialog) }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(Res.string.marketplace_invitation_ineligible_title)) },
            text = { Text(stringResource(Res.string.marketplace_invitation_ineligible_body)) },
            confirmButton = {
                TextButton(onClick = dismiss) {
                    Text(stringResource(Res.string.marketplace_invitation_ineligible_confirm))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.jobs_review_service_invitation),
                onBack = onBack
            )
        },
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    JobPrimaryButton(
                        title = stringResource(Res.string.jobs_send_invitation),
                        onClick = {
                            viewModel.onEvent(
                                ReviewInvitationUiEvent.SubmitInvitation(
                                    providerId = invitation.provider.id,
                                    draft = invitation.jobDraft
                                )
                            )
                        },
                        enabled = !uiState.isSubmitting,
                        isLoading = uiState.isSubmitting
                    )

                    val inlineError = when (uiState.error) {
                        InvitationError.INVALID_REQUEST -> Res.string.marketplace_invalid_request
                        InvitationError.PHOTO_UPLOAD_FAILED -> Res.string.request_upload_failed
                        InvitationError.SEND_FAILED -> Res.string.marketplace_action_failed
                        else -> null
                    }
                    inlineError?.let { error ->
                        Text(
                            text = stringResource(error),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

//                    Text(
//                        text = stringResource(Res.string.jobs_the_provider_will_have_24_hours_to_accept_or_decline),
//                        fontSize = 10.sp,
//                        color = secondaryText,
//                        textAlign = TextAlign.Center
//                    )
                }
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                horizontal = 12.dp,
                vertical = 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
//            item {
//                Text(
//                    text = stringResource(Res.string.jobs_review_the_service_details_before_sending_your_request),
//                    fontSize = 12.sp,
//                    lineHeight = 17.sp,
//                    color = secondaryText
//                )
//            }

            item {
                ProviderInvitationCard(
                    provider = invitation.provider,
                    onViewProfile = onViewProvider
                )
            }

            item {
                InvitationServiceDetailsCard(
                    draft = invitation.jobDraft,
                    onEdit = onEditRequest,
                    onPhotoClick = { photo ->
                        previewPhoto = photo
                    }
                )
            }



            if (uiState.message.isNotBlank()) {
                item {
                    InvitationMessageCard(
                        value = uiState.message,
                        onValueChange = {
                            viewModel.onEvent(ReviewInvitationUiEvent.MessageChanged(it))
                        }
                    )
                }
            }


            item {
                InvitationInfoNotice(
                    message = stringResource(Res.string.jobs_sending_an_invitation_is_completely_free,Res.string.jobs_the_provider_will_have_24_hours_to_accept_or_decline),
                    description = stringResource(Res.string.jobs_no_upfront_payment_is_required_until_the_provider_accepts_and_mutually_agre),
                    icon = Res.drawable.info_icon
                )
            }
        }
        previewPhoto?.let { photo ->
            InvitationPhotoPreview(
                photo = photo,
                onDismiss = {
                    previewPhoto = null
                }
            )
        }
    }

}


