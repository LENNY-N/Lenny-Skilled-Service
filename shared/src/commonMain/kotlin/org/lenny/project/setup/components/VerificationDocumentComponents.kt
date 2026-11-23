package org.lenny.project.setup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint

private val verificationDocumentTypes = listOf(
    "Government ID",
    "Kebele ID Card",
    "Valid Passport",
    "Renewed Driver's License"
)

@Composable
internal fun VerificationDocumentTypeChips(
    selectedType: String,
    onTypeChange: (String) -> Unit,
    enabled: Boolean = true
) {
    SelectChips(verificationDocumentTypes, setOf(selectedType), enabled = enabled) { selection ->
        onTypeChange(selection.lastOrNull() ?: selectedType)
    }
}

@Composable
internal fun VerificationDocumentUploadCard(
    hasDocument: Boolean,
    onPickDocument: () -> Unit,
    enabled: Boolean,
    formatHint: String = stringResource(Res.string.setup_supported_pdf_jpg_and_png_maximum_file_size_depends_on_server_limits)
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.clickable(enabled = enabled, onClick = onPickDocument).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.upload_document_icon),
                contentDescription = null,
                tint = Color.Unspecified
            )
            Text(
                text = stringResource(
                    if (hasDocument) Res.string.setup_replace_document else Res.string.setup_upload_document_2
                ),
                fontWeight = FontWeight.SemiBold,
                color = primary
            )
            Hint(formatHint)
        }
    }
}

@Composable
internal fun VerificationDataProtectionNotice() {
    Column(
        modifier = Modifier.fillMaxWidth().background(tealTint, RoundedCornerShape(12.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(Res.drawable.password_icon),
                contentDescription = null,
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
        Hint(stringResource(Res.string.setup_your_verification_documents_are_protected_and_are_not_displayed_publicly))
    }
}
