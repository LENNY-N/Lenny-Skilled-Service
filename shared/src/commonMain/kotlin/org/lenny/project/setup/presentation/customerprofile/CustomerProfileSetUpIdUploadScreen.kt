package org.lenny.project.setup.presentation.customerprofile

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.setup.components.*
import org.lenny.project.theme.errorRed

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
    isSubmitting: Boolean = false,
    errorMessage: String? = null
) {
    val hasDocument = !selectedFileName.isNullOrBlank()

    ProfilePage(
        title = stringResource(Res.string.setup_customer_profile_setup),
        subtitle = stringResource(Res.string.setup_verify_your_profile_required),
        onBack = onBack,
        buttonText = stringResource(if (isSubmitting) Res.string.setup_submitting else Res.string.provider_setup_submit),
        onContinue = onSubmit,
        continueEnabled = !isSubmitting && selectedDocumentType.isNotBlank() && hasDocument
    ) {
        Hint(stringResource(Res.string.setup_id_required))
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

    }
}
