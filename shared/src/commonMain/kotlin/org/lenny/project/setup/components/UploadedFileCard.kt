package org.lenny.project.setup.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.edit_profile_replace
import lenny.shared.generated.resources.profile_remove_range
import lenny.shared.generated.resources.setup_change_document
import lenny.shared.generated.resources.setup_delete_document
import lenny.shared.generated.resources.setup_uploaded_document
import lenny.shared.generated.resources.setup_uploaded_just_now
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import lenny.shared.generated.resources.id_icon
import lenny.shared.generated.resources.replace_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun UploadedFileCard(
    fileName: String,
    fileSize: String,
    uploadedAt: String = stringResource(Res.string.setup_uploaded_just_now),
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(softSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(Res.drawable.id_icon),
                        contentDescription = stringResource(Res.string.setup_uploaded_document),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = fileName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "$fileSize • $uploadedAt",
                        fontSize = 12.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    20.dp,
                    Alignment.End
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clickable(
                        enabled = enabled,
                        onClick = onReplace
                    ),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.replace_icon),
                        contentDescription = stringResource(Res.string.setup_change_document),
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )

                    Text(
                        text = stringResource(Res.string.edit_profile_replace),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = primary
                    )
                }

                Row(
                    modifier = Modifier.clickable(
                        enabled = enabled,
                        onClick = onRemove
                    ),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(Res.drawable.delete_icon),
                        contentDescription = stringResource(Res.string.setup_delete_document),
                        tint = errorRed,
                        modifier = Modifier.size(18.dp)
                    )

                    Text(
                        text = stringResource(Res.string.profile_remove_range),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = errorRed
                    )
                }
            }
        }
    }
}
