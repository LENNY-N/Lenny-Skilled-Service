package org.lenny.project.jobs

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_no_upfront_payment_is_required_until_the_provider_accepts_and_mutually_agre
import lenny.shared.generated.resources.jobs_review_service_invitation
import lenny.shared.generated.resources.jobs_review_the_service_details_before_sending_your_request
import lenny.shared.generated.resources.jobs_send_invitation
import lenny.shared.generated.resources.jobs_sending_an_invitation_is_completely_free
import lenny.shared.generated.resources.jobs_the_provider_will_have_24_hours_to_accept_or_decline
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.kitchen_work_image
import org.jetbrains.compose.resources.painterResource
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
    onBack: () -> Unit,
    onSend: (ServiceInvitation) -> Unit,
    onEditRequest: () -> Unit = {},
    onViewProvider: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var previewPhoto by remember {
        mutableStateOf<JobPhoto?>(null)
    }
    var message by remember(invitation) {
        mutableStateOf(invitation.message)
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
                            onSend(
                                invitation.copy(message = message)
                            )
                        }
                    )

                    Text(
                        text = stringResource(Res.string.jobs_the_provider_will_have_24_hours_to_accept_or_decline),
                        fontSize = 10.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )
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
            item {
                Text(
                    text = stringResource(Res.string.jobs_review_the_service_details_before_sending_your_request),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = secondaryText
                )
            }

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
                    photoPainter = {
                        Res.drawable.kitchen_work_image

                    },

                    onPhotoClick = { photo ->
                        previewPhoto = photo
                    }
                )
            }


            item {
                InvitationMessageCard(
                    value = message,
                    onValueChange = { message = it }
                )
            }

            item {
                InvitationInfoNotice(
                    message = stringResource(Res.string.jobs_sending_an_invitation_is_completely_free),
                    description = stringResource(Res.string.jobs_no_upfront_payment_is_required_until_the_provider_accepts_and_mutually_agre),
                    icon = Res.drawable.info_icon
                )
            }
        }
        previewPhoto?.let { photo ->
            InvitationPhotoPreview(
                photo = photo,
                painter = painterResource(
                    Res.drawable.kitchen_work_image
                ),
                onDismiss = {
                    previewPhoto = null
                }
            )
        }
    }

}


