package org.lenny.project.setup.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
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
    modifier: Modifier = Modifier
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
                    if (!hasFile) Modifier.clickable(onClick = onUpload)
                    else Modifier
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = if (hasFile)
                        painterResource(Res.drawable.document_icon_2)
                    else painterResource(Res.drawable.upload_document_icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (hasFile) fileName.orEmpty()
                    else "Upload CV/Resume",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (hasFile) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${fileName.orEmpty().substringAfterLast('.', "File").uppercase()} • ${fileSize.orEmpty()} •",
                            fontSize = 9.5.sp,
                            color = secondaryText,
                            maxLines = 1
                        )
                        Text(
                            text = "Uploaded",
                            fontSize = 9.5.sp,
                            color = primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        text = "PDF or DOCX document",
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
            }

            if (hasFile) {
                TextButton(
                    onClick = onUpload,
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    Text(
                        "Replace",
                        fontSize = 10.sp,
                        color = primary
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(25.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.delete_icon),
                        contentDescription = "Remove CV",
                        tint = secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
