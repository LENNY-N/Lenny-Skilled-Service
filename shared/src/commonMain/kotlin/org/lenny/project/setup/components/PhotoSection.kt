package org.lenny.project.setup.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.util.toImageBitmap
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.camera_icon
import lenny.shared.generated.resources.image_icon
import lenny.shared.generated.resources.second_camera_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text_black

@Composable
fun PhotoSection(
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    photo: PlatformFile?
) {
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = photo
    ) {
        value = photo?.let {
            runCatching { it.toImageBitmap() }.getOrNull()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Section("Add a profile photo", "Help service providers recognize who they're working with.")
        Column(
            Modifier.fillMaxWidth().background(surface, cardShape).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(94.dp)
                    .background(softSurface, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {

                    Image(
                        bitmap = imageBitmap!!,
                        contentDescription = "Profile photo",
                        modifier = Modifier.size(52.dp),
                        contentScale = ContentScale.Crop
                    )
                } else {
                Image(
                    painter = painterResource(Res.drawable.image_icon),
                    "image icon",
                    modifier = Modifier.align(
                        Alignment.Center
                    ).size(52.dp)
                )
                Icon(
                    painterResource(Res.drawable.second_camera_icon),
                    "camera icon",
                    modifier = Modifier.align(
                        Alignment.BottomEnd
                    ).size(24.dp),
                    tint = Color.Unspecified
                )
            }
            }
            OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(Res.drawable.camera_icon),
                        "camera icon",
                        modifier = Modifier.size(12.dp),
                        tint = primary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (photo == null) {
                        "Upload Picture"
                    } else {
                        "Change Picture"
                    }, color = text_black)
                }
            }
            OutlinedButton(
                onClick = onTakePhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Take Photo", color = text_black)
            }

            if (photo != null) {
                TextButton(onClick = onRemovePhoto) {
                    Text(
                        text = "Remove Photo",
                        color = errorRed
                    )
                }
            }
            Hint("PNG, JPG up to 5MB. Good lighting and a clear, friendly face are recommended.")
        }
        TextButton(
            onClick = { /* Skipping simply keeps the current profile picture empty. */ },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Skip for Now", color = primary)
        }
    }
}
