package org.lenny.project.setup.presentation.customerprofile

import lenny.shared.generated.resources.setup_your_verification_documents_are_protected_and_are_not_displayed_publicly
import lenny.shared.generated.resources.setup_supported_pdf_jpg_and_png_maximum_file_size_depends_on_server_limits
import lenny.shared.generated.resources.setup_identity_verification_is_optional_you_can_submit_your_documents_now_or_comp
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.provider_setup_skip
import lenny.shared.generated.resources.provider_setup_submit
import lenny.shared.generated.resources.setup_customer_profile_setup
import lenny.shared.generated.resources.setup_data_protection
import lenny.shared.generated.resources.setup_data_protection_governance
import lenny.shared.generated.resources.setup_replace_document
import lenny.shared.generated.resources.setup_select_your_identification_document_and_upload_it_for_review
import lenny.shared.generated.resources.setup_submitting
import lenny.shared.generated.resources.setup_upload_document
import lenny.shared.generated.resources.setup_upload_document_2
import lenny.shared.generated.resources.setup_verification_documents
import lenny.shared.generated.resources.setup_verify_your_profile_optional
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.upload_document_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.setup.components.Section
import org.lenny.project.setup.components.SelectChips
import org.lenny.project.setup.components.UploadedFileCard
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
fun CustomerProfileSetUpIdUploadScreen(
    selectedDocumentType: String,
    onDocumentTypeChange: (String) -> Unit,
    onPickDocument: () -> Unit,
    selectedFileName: String? = null,
    selectedFileSize: String = "",
    onRemoveDocument: () -> Unit = {},
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    onSkip: () -> Unit,
    isSubmitting: Boolean = false,
    errorMessage: String? = null
) {
    val hasDocument = !selectedFileName.isNullOrBlank()

    ProfilePage(
        title = stringResource(Res.string.setup_customer_profile_setup),
        subtitle = stringResource(Res.string.setup_verify_your_profile_optional),
        onBack = onBack,
        buttonText = if (isSubmitting) {
            stringResource(Res.string.setup_submitting)
        } else {
            stringResource(Res.string.provider_setup_submit)
        },
        onContinue = onSubmit,
        continueEnabled = !isSubmitting &&
                selectedDocumentType.isNotBlank() &&
                hasDocument
    ) {

        Hint(
            stringResource(Res.string.setup_identity_verification_is_optional_you_can_submit_your_documents_now_or_comp)
        )

        Section(
            stringResource(Res.string.setup_verification_documents),
            stringResource(Res.string.setup_select_your_identification_document_and_upload_it_for_review)
        )

        SelectChips(
            listOf(
                "Government ID",
                "Kebele ID Card",
                "Valid Passport",
                "Renewed Driver's License"
            ),
            setOf(selectedDocumentType)
        ) { selection ->
            onDocumentTypeChange(
                selection.lastOrNull() ?: selectedDocumentType
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .clickable(
                        enabled = !isSubmitting,
                        onClick = onPickDocument
                    )
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.upload_document_icon
                    ),
                    contentDescription = stringResource(Res.string.setup_upload_document),
                    tint = Color.Unspecified
                )

                Text(
                    text = if (hasDocument) {
                        stringResource(Res.string.setup_replace_document)
                    } else {
                        stringResource(Res.string.setup_upload_document_2)
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )

                Hint(
                    stringResource(Res.string.setup_supported_pdf_jpg_and_png_maximum_file_size_depends_on_server_limits)
                )
            }
        }

        if (hasDocument) {
            UploadedFileCard(
                fileName = selectedFileName,
                fileSize = selectedFileSize,
                onReplace = onPickDocument,
                onRemove = onRemoveDocument
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    tealTint,
                    RoundedCornerShape(12.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.password_icon
                    ),
                    contentDescription = stringResource(Res.string.setup_data_protection),
                    tint = primary
                )

                Spacer(Modifier.width(5.dp))

                Text(
                    text = stringResource(Res.string.setup_data_protection_governance),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = primary
                )
            }

            Hint(
                stringResource(Res.string.setup_your_verification_documents_are_protected_and_are_not_displayed_publicly)
            )
        }
        errorMessage?.let { message ->
            Text(
                text = message,
                color = errorRed
            )
        }
        TextButton(
            onClick = onSkip,
            enabled = !isSubmitting,
            modifier = Modifier.align(
                Alignment.CenterHorizontally
            )
        ) {
            Text(
                text = stringResource(Res.string.provider_setup_skip),
                color = text
            )
        }
    }
}