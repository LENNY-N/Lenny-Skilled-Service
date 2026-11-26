package org.lenny.project.jobs.components

import lenny.shared.generated.resources.ui_photos_attached
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_attached_media
import lenny.shared.generated.resources.jobs_tap_to_expand
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.second_camera_icon
import coil3.compose.rememberAsyncImagePainter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.JobPhoto
import org.lenny.project.theme.*

@Composable
fun InvitationAttachedMedia(
    photos: List<JobPhoto>,
    onPhotoClick: (JobPhoto) -> Unit,
    modifier: Modifier = Modifier,
    photoPainter: (JobPhoto) -> DrawableResource? = { null }
) {
    if (photos.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(Res.string.jobs_attached_media),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = secondaryText
        )

        photos.forEach { photo ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(softSurface)
                    .clickable { onPhotoClick(photo) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(border),
                    contentAlignment = Alignment.Center
                ) {
                    val painter = photo.drawableResource ?: photoPainter(photo)

                    if (photo.bytes != null) {
                        Image(
                            painter = rememberAsyncImagePainter(photo.bytes),
                            contentDescription = photo.label,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (painter != null) {
                        Image(
                            painter = painterResource(painter),
                            contentDescription = photo.label,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.second_camera_icon),
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pluralStringResource(Res.plurals.ui_photos_attached, photos.size, photos.size),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = text
                    )

                    Text(
                        text = photo.label,
                        fontSize = 13.sp,
                        color = secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = stringResource(Res.string.jobs_tap_to_expand),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
            }
        }
    }
}
