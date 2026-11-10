package org.lenny.project.jobs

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
                title = "Review Service Invitation",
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
                        title = "Send Invitation",
                        onClick = {
                            onSend(
                                invitation.copy(message = message)
                            )
                        }
                    )

                    Text(
                        text = "◷ The provider will have 24 hours to accept or decline.",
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
                    text = "Review the service details before sending your request.",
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
                    message = "Sending an invitation is completely free.",
                    description = "No upfront payment is required until the provider accepts and mutually agreed project terms are established.",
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


