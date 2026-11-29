package org.lenny.project.setup.components

import coil3.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.util.toImageBitmap
import kotlinx.coroutines.CancellationException
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.*

@Composable
fun PhotoSection(
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    photo: PlatformFile?,
    enabled: Boolean = true,
    description: String = stringResource(Res.string.profile_photo_customer_hint),
    onPhotoError: () -> Unit = {},
    savedPhoto: Any? = null
) {
    val reportError by rememberUpdatedState(onPhotoError)
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photo) {
        value = null
        try {
            value = photo?.toImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            reportError()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Section(stringResource(Res.string.profile_photo_title), description)
        Column(
            Modifier.fillMaxWidth().background(surface, cardShape).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(94.dp).background(softSurface, CircleShape), contentAlignment = Alignment.Center) {
                imageBitmap?.let { bitmap ->
                    Image(bitmap = bitmap, contentDescription = stringResource(Res.string.profile_photo_description),
                        modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } ?: if (photo == null && savedPhoto != null) {
                    AsyncImage(model = savedPhoto, contentDescription = stringResource(Res.string.profile_photo_description),
                        modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } else Image(painterResource(Res.drawable.image_icon),
                    contentDescription = stringResource(Res.string.profile_photo_description), modifier = Modifier.size(52.dp))
                if (imageBitmap == null && savedPhoto == null) {
                    Icon(painterResource(Res.drawable.second_camera_icon), contentDescription = null,
                        modifier = Modifier.align(Alignment.BottomEnd).size(24.dp), tint = Color.Unspecified)
                }
            }
            OutlinedButton(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
                Icon(painterResource(Res.drawable.camera_icon), contentDescription = null, modifier = Modifier.size(12.dp), tint = primary)
                Spacer(Modifier.width(5.dp))
                Text(stringResource(if (photo == null) Res.string.profile_photo_choose else Res.string.profile_photo_change), color = text_black)
            }
            OutlinedButton(onClick = onTakePhoto, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
                Text(stringResource(Res.string.profile_photo_camera), color = text_black)
            }
            if (photo != null) {
                TextButton(onClick = onRemovePhoto, enabled = enabled) {
                    Text(stringResource(Res.string.profile_photo_remove), color = errorRed)
                }
            }
            Hint(stringResource(Res.string.profile_photo_format))
        }
    }
}
