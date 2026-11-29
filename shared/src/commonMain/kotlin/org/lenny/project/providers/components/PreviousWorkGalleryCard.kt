package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import coil3.compose.SubcomposeAsyncImage
import org.lenny.project.utils.components.shimmer
import lenny.shared.generated.resources.providers_no_photo
import lenny.shared.generated.resources.providers_verified_work
import lenny.shared.generated.resources.providers_view_full_details
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon_2
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.*

@Composable
fun PreviousWorkGalleryCard(
    item: org.lenny.project.providers.components.ProviderWorkItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = surface,
        shadowElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .background(softSurface)
            ) {
                ProviderWorkImage(item, Modifier.fillMaxSize())

                if (item.verified) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconText(
                            icon = Res.drawable.right_icon_2,
                            textColor = surface,
                            tint = surface,
                            text = stringResource(Res.string.providers_verified_work)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = item.description,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = secondaryText,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = stringResource(Res.string.providers_view_full_details),
                    modifier = Modifier.padding(vertical = 4.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
            }
        }
    }
}


@Composable
internal fun ProviderWorkImage(item: ProviderWorkItem, modifier: Modifier = Modifier) {
    when {
        item.imageUrl != null -> SubcomposeAsyncImage(
            model = providerPhotoModel(item.imageUrl, item.protectedPhotoPath),
            contentDescription = item.title,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            loading = { Box(Modifier.fillMaxSize().shimmer()) },
            error = { WorkPhotoPlaceholder(Modifier.fillMaxSize()) }
        )
        item.image != null -> Image(
            painter = painterResource(item.image),
            contentDescription = item.title,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
        else -> WorkPhotoPlaceholder(modifier)
    }
}

@Composable
private fun WorkPhotoPlaceholder(modifier: Modifier) {
    Box(modifier.background(softSurface), contentAlignment = Alignment.Center) {
        Text(stringResource(Res.string.providers_no_photo), fontSize = 12.sp, color = secondaryText)
    }
}
