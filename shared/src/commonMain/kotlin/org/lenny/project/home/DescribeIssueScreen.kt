package org.lenny.project.home



import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import org.lenny.project.home.components.JobHeader
import org.lenny.project.home.components.JobIcon
import org.lenny.project.home.components.JobPhotoTile
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.home.components.JobSection
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun DescribeIssueScreen(
    description: String,
    onDescriptionChange: (String) -> Unit,
    photos: List<JobPhoto>,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (JobPhoto) -> Unit,
    onBack: () -> Unit,
    onSuggestService: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            TopBar(
                title = "Describe the issue",
                onBack = onBack
            )
        },
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 4.dp
            ) {
                JobPrimaryButton(
                    title = "Suggest Service →",
                    onClick = onSuggestService,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 14.dp
                    ),
                    enabled = description.isNotBlank()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Describe what you need",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Text(
                "Tell us about the problem or service you need, and we'll help identify the right service category. Specific details help accuracy.",
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 18.sp
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 500) {
                        onDescriptionChange(it)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp),
                minLines = 7,
                placeholder = {
                    Text(
                        "Describe the issue, where it occurs and what you've tried...",
                        fontSize = 12.sp
                    )
                },
                textStyle = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                supportingText = {
                    Text(
                        "${description.length}/500",
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 10.sp,
                        color = secondaryText
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = border,
                    focusedContainerColor = surface,
                    unfocusedContainerColor = surface
                )
            )

            Spacer(Modifier.height(5.dp))

            JobSection(
                title = "Add Photos — Optional",
                subtitle = "Add photos that may help explain the problem."
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (photos.size < 4) {
                    item {
                        JobPhotoTile(
                            label = "Add Photo",
                            onClick = onAddPhoto
                        )
                    }
                }

                items(photos.size) { index ->
                    val photo = photos[index]

                    Box {
                        JobPhotoTile(
                            label = photo.label,
                            onClick = {
                                onRemovePhoto(photo)
                            }
                        )

                        Text(
                            "×",
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clickable {
                                    onRemovePhoto(photo)
                                }
                                .padding(6.dp),
                            color = text
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
//                JobIcon(
//                    Res.drawable.job_list,
//                    size = 20
//                )

                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "What happens next?",
                        fontSize = 12.sp,
                        color = text,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "Our system matches the description to relevant trade specialties before you review available technicians.",
                        fontSize = 11.sp,
                        color = secondaryText,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
