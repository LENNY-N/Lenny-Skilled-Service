package org.lenny.project.setup.presentation.customerprofile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.kyc.presentation.KycFlowScreen
import org.lenny.project.profile.domain.ProfileRole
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
    onKycCompleted: () -> Unit = onSubmit,
    isSubmitting: Boolean = false,
    errorMessage: String? = null
) {
    // val hasDocument = !selectedFileName.isNullOrBlank()
    var showKycCameraFlow by remember { mutableStateOf(false) }

    if (showKycCameraFlow) {
        Dialog(
            onDismissRequest = { showKycCameraFlow = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            KycFlowScreen(
                role = ProfileRole.CUSTOMER,
                startAtStatusIfSubmitted = true,
                onExit = { showKycCameraFlow = false },
                onCompleted = {
                    showKycCameraFlow = false
                    onKycCompleted()
                }
            )
        }
    }

    ProfilePage(
        title = stringResource(Res.string.setup_customer_profile_setup),
        subtitle = stringResource(Res.string.setup_verify_your_profile_required),
        onBack = onBack,
        buttonText = stringResource(Res.string.kyc_start_button),
        onContinue = { showKycCameraFlow = true },
        continueEnabled = !isSubmitting
    ) {
        Hint(stringResource(Res.string.setup_id_required))
        /* Legacy document picker components replaced by AI-assisted KYC flow.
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
        */

        VerificationDataProtectionNotice()
        errorMessage?.let { message ->
            Text(text = message, color = errorRed)
        }

    }
}
