package org.lenny.project.setup.presentation.verification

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.upload_document_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.setup.components.Section
import org.lenny.project.setup.components.SelectChips
import org.lenny.project.setup.components.UploadedFileCard
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text


@Composable
fun ProviderVerificationScreen(
    selectedDocumentType: String, onDocumentTypeChange: (String) -> Unit,
    onPickDocument: () -> Unit,
    onBack: () -> Unit, onContinue: () -> Unit
) {
    ProfilePage(
        "Provider Profile Setup",
        "Verify your profile",
        onBack,
        "Submit for Review",
        onContinue
    ) {
        Hint("Submit your verification information for review. Approved providers are trusted by customers.")
        Section(
            "Verification Documents",
            "Upload the identity or other documentation applicable to your business."
        )
        SelectChips(
            listOf("Government ID", "Kebele ID Card", "Valid Passport", "Renewed Driver's License"),
            setOf(selectedDocumentType)
        ) { onDocumentTypeChange(it.lastOrNull() ?: selectedDocumentType) }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp).clickable(onClick = onPickDocument),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    painter = painterResource(Res.drawable.upload_document_icon),
                    "upload_document_icon",
                    tint = Color.Unspecified
                )
                Text("Upload Document", fontWeight = FontWeight.SemiBold, color = primary)
                Hint("Supported: PDF, JPG and PNG. Maximum file size depends on server limits.")
            }

        }
        UploadedFileCard(
            fileName = "National_ID_Front_Dawit_A.pdf",
            fileSize = "2.4 MB",
            onReplace = {
                // Open document picker
            },
            onRemove = {
                // Remove uploaded document
            }
        )
        // Your picker should update the attached document state after successful selection.
        Column(
            Modifier.fillMaxWidth().background(tealTint, RoundedCornerShape(12.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(modifier = Modifier, verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(Res.drawable.password_icon),
                    "safe_icon",
                    tint = primary
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    "Data Protection & Governance",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = primary
                )
            }
            Hint("Your verification documents are protected and are not displayed publicly.")
        }
        TextButton(
            onClick = onContinue,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Do This Later", color = text) }
    }
}
