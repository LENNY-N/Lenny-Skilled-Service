package org.lenny.project.setup.presentation.customerprofile

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.setup.components.*
import org.lenny.project.theme.errorRed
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
        buttonText = stringResource(if (isSubmitting) Res.string.setup_submitting else Res.string.provider_setup_submit),
        onContinue = onSubmit,
        continueEnabled = !isSubmitting && selectedDocumentType.isNotBlank() && hasDocument
    ) {
        Hint(stringResource(Res.string.setup_identity_verification_is_optional_you_can_submit_your_documents_now_or_comp))
        Section(
            stringResource(Res.string.setup_verification_documents),
            stringResource(Res.string.setup_select_your_identification_document_and_upload_it_for_review)
        )
        VerificationDocumentTypeChips(selectedDocumentType, onDocumentTypeChange)
        VerificationDocumentUploadCard(hasDocument, onPickDocument, enabled = !isSubmitting)

        if (hasDocument) {
            UploadedFileCard(
                fileName = selectedFileName,
                fileSize = selectedFileSize,
                onReplace = onPickDocument,
                onRemove = onRemoveDocument
            )
        }

        VerificationDataProtectionNotice()
        errorMessage?.let { message ->
            Text(text = message, color = errorRed)
        }
        TextButton(
            onClick = onSkip,
            enabled = !isSubmitting,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(Res.string.provider_setup_skip), color = text)
        }
    }
}
