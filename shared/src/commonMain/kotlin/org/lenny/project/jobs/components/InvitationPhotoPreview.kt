package org.lenny.project.jobs.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import coil3.compose.rememberAsyncImagePainter
import org.jetbrains.compose.resources.painterResource
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.second_camera_icon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.lenny.project.home.JobPhoto
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface

@Composable
fun InvitationPhotoPreview(
    photo: JobPhoto,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(surface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = photo.bytes?.let { rememberAsyncImagePainter(it) }
                    ?: painterResource(photo.drawableResource ?: Res.drawable.second_camera_icon),
                contentDescription = photo.label,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentScale = ContentScale.Fit
            )

            Text(
                text = photo.label,
                fontSize = 12.sp,
                color = secondaryText
            )
        }
    }
}
