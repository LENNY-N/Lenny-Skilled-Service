package org.lenny.project.profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_document_symbol
import lenny.shared.generated.resources.edit_profile_identity_title
import lenny.shared.generated.resources.edit_profile_identity_verification
import lenny.shared.generated.resources.edit_profile_no_identity_document_submitted
import lenny.shared.generated.resources.edit_profile_not_submitted
import lenny.shared.generated.resources.edit_profile_upload_document
import lenny.shared.generated.resources.edit_profile_verified_badge
import lenny.shared.generated.resources.edit_profile_view_document
import lenny.shared.generated.resources.id_icon
import lenny.shared.generated.resources.replace_icon
import lenny.shared.generated.resources.visible_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.home.components.IconText
import org.lenny.project.profile.presentation.ProfileDocumentUi
import org.lenny.project.theme.primary
import org.lenny.project.theme.primaryDark
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.secondaryText as profileSecondary
import org.lenny.project.theme.surface as profileSurface
import org.lenny.project.theme.tealTint as profileTealTint
import org.lenny.project.theme.text as profileText

@Composable
internal fun IdentitySection(
    document: ProfileDocumentUi?,
    onViewDocument: () -> Unit,
    onReplaceDocument: () -> Unit,
    replaceLabel: String,
    canReplaceDocument: Boolean = true,
    showUploadAgain: Boolean = false
) {
    Section(stringResource(Res.string.edit_profile_identity_verification)) {
        if (document == null) {
            Text(
                stringResource(Res.string.edit_profile_no_identity_document_submitted),
                fontSize = 11.sp,
                color = profileSecondary
            )
            Text(
                stringResource(Res.string.edit_profile_upload_document),
                modifier = Modifier.clickable(
                    enabled = canReplaceDocument,
                    onClick = onReplaceDocument
                ),
                color = profilePrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(profileTealTint, RoundedCornerShape(7.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {

                Icon(
                    painter = painterResource(Res.drawable.id_icon),
                    "id icon",
                    modifier = Modifier.size(30.dp).weight(0.15f),
                    tint = Color.Unspecified
                )
                Column(Modifier.weight(0.5f)) {
                    Text(
                        document.title.ifBlank { stringResource(Res.string.edit_profile_identity_title) },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = profileText
                    )
                    Text(document.fileName, color = profileSecondary, fontSize = 9.sp, maxLines = 1)
                }
                Text(
                    if (document.isVerified) stringResource(Res.string.edit_profile_verified_badge) else document.status.ifBlank {
                        stringResource(
                            Res.string.edit_profile_not_submitted
                        )
                    }.uppercase(),
                    color = profilePrimary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(0.35f)
                )
            }
            if (showUploadAgain) Row(
                Modifier.fillMaxWidth().padding(horizontal = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
//                IconText(
//                    icon=Res.drawable.visible_icon,
//                    tint = primary,
//                    textColor = primary,
//                    text =   stringResource(Res.string.edit_profile_view_document),
//                    modifier = Modifier.clickable(onClick = onViewDocument)
//
//                )

//                Text(
//                    stringResource(Res.string.edit_profile_view_document),
//                    color = profilePrimary,
//                    fontSize = 10.sp,
//                    modifier = Modifier.clickable(onClick = onViewDocument)
//                )
                IconText(
                    icon = Res.drawable.replace_icon,
                    replaceLabel,
                    tint = secondaryText,
                    modifier = Modifier
                        .clickable(enabled = canReplaceDocument, onClick = onReplaceDocument),
                    textColor = secondaryText
                )

            }
        }
    }
}
