package org.lenny.project.home

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_add_photo
import lenny.shared.generated.resources.home_add_photos_optional
import lenny.shared.generated.resources.home_add_photos_that_may_help_explain_the_problem
import lenny.shared.generated.resources.home_describe_the_issue
import lenny.shared.generated.resources.home_describe_the_issue_where_it_occurs_and_what_you_ve_tried
import lenny.shared.generated.resources.home_describe_what_you_need
import lenny.shared.generated.resources.home_our_system_matches_the_description_to_relevant_trade_specialties_before_you
import lenny.shared.generated.resources.home_suggest_service
import org.lenny.project.home.domain.repository.MIN_SUGGESTION_DESCRIPTION_LENGTH
import org.lenny.project.home.domain.repository.MAX_SUGGESTION_DESCRIPTION_LENGTH
import lenny.shared.generated.resources.suggestion_loading
import lenny.shared.generated.resources.suggestion_unavailable
import lenny.shared.generated.resources.suggestion_no_match
import org.lenny.project.home.presentation.describeissue.DescribeIssueError
import lenny.shared.generated.resources.suggestion_failed
import lenny.shared.generated.resources.suggestion_choose_manually
import lenny.shared.generated.resources.suggestion_description_required
import lenny.shared.generated.resources.suggestion_character_count
import lenny.shared.generated.resources.home_tell_us_about_the_problem_or_service_you_need_and_we_ll_help_identify_the_r
import lenny.shared.generated.resources.home_what_happens_next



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
    onChooseManually: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    error: DescribeIssueError? = null
) {
    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.home_describe_the_issue),
                onBack = onBack
            )
        },
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 4.dp
            ) {
                JobPrimaryButton(
                    title = stringResource(if (isLoading) Res.string.suggestion_loading else Res.string.home_suggest_service),
                    onClick = onSuggestService,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 14.dp
                    ),
                    enabled = !isLoading && description.trim().length in MIN_SUGGESTION_DESCRIPTION_LENGTH..MAX_SUGGESTION_DESCRIPTION_LENGTH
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
                stringResource(Res.string.home_describe_what_you_need),
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Text(
                stringResource(Res.string.home_tell_us_about_the_problem_or_service_you_need_and_we_ll_help_identify_the_r),
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 18.sp
            )

            OutlinedTextField(
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                value = description,
                onValueChange = {
                    if (it.length <= MAX_SUGGESTION_DESCRIPTION_LENGTH) {
                        onDescriptionChange(it)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp),
                minLines = 7,
                placeholder = {
                    Text(
                        stringResource(Res.string.home_describe_the_issue_where_it_occurs_and_what_you_ve_tried),
                        fontSize = 12.sp
                    )
                },
                textStyle = TextStyle(
                    fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                supportingText = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(Res.string.suggestion_description_required, MIN_SUGGESTION_DESCRIPTION_LENGTH),
                            modifier = Modifier.weight(1f),
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                        Text(stringResource(Res.string.suggestion_character_count, description.length, MAX_SUGGESTION_DESCRIPTION_LENGTH), fontSize = 10.sp, color = secondaryText)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primary,
                    unfocusedBorderColor = border,
                    focusedContainerColor = surface,
                    unfocusedContainerColor = surface
                )
            )

            if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error != null) {
                val message = when (error) {
                    DescribeIssueError.UNAVAILABLE -> Res.string.suggestion_unavailable
                    DescribeIssueError.NO_SUGGESTION -> Res.string.suggestion_no_match
                    DescribeIssueError.GENERIC -> Res.string.suggestion_failed
                }
                Text(stringResource(message), color = MaterialTheme.colorScheme.error)
            }
            onChooseManually?.let { action ->
                TextButton(onClick = action) {
                    Text(stringResource(Res.string.suggestion_choose_manually))
                }
            }

            Spacer(Modifier.height(5.dp))

            JobSection(
                title = stringResource(Res.string.home_add_photos_optional),
                subtitle = stringResource(Res.string.home_add_photos_that_may_help_explain_the_problem)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (photos.size < 4) {
                    item {
                        JobPhotoTile(
                            label = stringResource(Res.string.home_add_photo),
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
                        stringResource(Res.string.home_what_happens_next),
                        fontSize = 12.sp,
                        color = text,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        stringResource(Res.string.home_our_system_matches_the_description_to_relevant_trade_specialties_before_you),
                        fontSize = 11.sp,
                        color = secondaryText,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
