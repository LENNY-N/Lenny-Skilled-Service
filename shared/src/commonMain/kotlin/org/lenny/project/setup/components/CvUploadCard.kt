package org.lenny.project.setup.components

import lenny.shared.generated.resources.setup_file
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.edit_profile_replace
import lenny.shared.generated.resources.setup_pdf_or_docx_document
import lenny.shared.generated.resources.setup_remove_cv
import lenny.shared.generated.resources.setup_upload_cv_resume
import lenny.shared.generated.resources.setup_uploaded
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.delete_icon
import lenny.shared.generated.resources.document_icon_2
import lenny.shared.generated.resources.upload_document_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun CvUploadCard(
    fileName: String? = null,
    fileSize: String? = null,
    onUpload: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    selectedStatus: String = stringResource(Res.string.setup_uploaded),
    emptyHint: String = stringResource(Res.string.setup_pdf_or_docx_document),
    enabled: Boolean = true
) {
    val hasFile = !fileName.isNullOrBlank()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!hasFile) Modifier.clickable(enabled = enabled, onClick = onUpload)
                    else Modifier
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = if (hasFile)
                        painterResource(Res.drawable.document_icon_2)
                    else painterResource(Res.drawable.upload_document_icon),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (hasFile) fileName.orEmpty()
                    else stringResource(Res.string.setup_upload_cv_resume),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (hasFile) {
                    Column {
                        Text(
                            text = "${fileName.orEmpty().substringAfterLast('.', stringResource(Res.string.setup_file)).uppercase()} • ${fileSize.orEmpty()}",
                            fontSize = 11.sp,
                            color = secondaryText,
                            maxLines = 1
                        )
                        Text(
                            text = selectedStatus,
                            fontSize = 11.sp,
                            color = primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        text = emptyHint,
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
            }

            if (hasFile) {
                TextButton(
                    onClick = onUpload,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    Text(
                        stringResource(Res.string.edit_profile_replace),
                        fontSize = 10.sp,
                        color = primary
                    )
                }

                IconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    modifier = Modifier.size(25.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.delete_icon),
                        contentDescription = stringResource(Res.string.setup_remove_cv),
                        tint = secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
