package org.lenny.project.setup.presentation.customerprofile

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
        title = "Customer Profile Setup",
        subtitle = "Verify your profile (Optional)",
        onBack = onBack,
        buttonText = if (isSubmitting) {
            "Submitting..."
        } else {
            "Submit for Review"
        },
        onContinue = onSubmit,
        continueEnabled = !isSubmitting &&
                selectedDocumentType.isNotBlank() &&
                hasDocument
    ) {

        Hint(
            "Identity verification is optional. You can submit " +
                    "your documents now or complete this step later."
        )

        Section(
            "Verification Documents",
            "Select your identification document and upload it for review."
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
                    contentDescription = "Upload document",
                    tint = Color.Unspecified
                )

                Text(
                    text = if (hasDocument) {
                        "Replace Document"
                    } else {
                        "Upload Document"
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )

                Hint(
                    "Supported: PDF, JPG and PNG. " +
                            "Maximum file size depends on server limits."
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
                    contentDescription = "Data protection",
                    tint = primary
                )

                Spacer(Modifier.width(5.dp))

                Text(
                    text = "Data Protection & Governance",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = primary
                )
            }

            Hint(
                "Your verification documents are protected " +
                        "and are not displayed publicly."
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
                text = "Do This Later",
                color = text
            )
        }
    }
}