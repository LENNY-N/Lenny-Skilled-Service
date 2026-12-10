package org.lenny.project.profile.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import coil3.compose.rememberAsyncImagePainter
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.add_icon
import lenny.shared.generated.resources.add_photo_icon
import lenny.shared.generated.resources.certificate_icon
import lenny.shared.generated.resources.delete_icon
import lenny.shared.generated.resources.document_icon_2
import lenny.shared.generated.resources.edit_profile_add_certificate
import lenny.shared.generated.resources.edit_profile_add_photo
import lenny.shared.generated.resources.edit_profile_cv_subtitle
import lenny.shared.generated.resources.edit_profile_cv_title
import lenny.shared.generated.resources.edit_profile_no_cv_uploaded
import lenny.shared.generated.resources.edit_profile_not_provided
import lenny.shared.generated.resources.edit_profile_pdf_document
import lenny.shared.generated.resources.edit_profile_photos_count
import lenny.shared.generated.resources.edit_profile_portfolio_subtitle
import lenny.shared.generated.resources.edit_profile_portfolio_title
import lenny.shared.generated.resources.edit_profile_professional_cv
import lenny.shared.generated.resources.edit_profile_project_photos
import lenny.shared.generated.resources.edit_profile_qualifications_subtitle
import lenny.shared.generated.resources.edit_profile_qualifications_title
import lenny.shared.generated.resources.edit_profile_replace_cv
import lenny.shared.generated.resources.edit_profile_supported_pdf
import lenny.shared.generated.resources.edit_profile_view_document
import lenny.shared.generated.resources.edit_profile_working_hours_subtitle
import lenny.shared.generated.resources.edit_profile_working_hours_title
import lenny.shared.generated.resources.profile_available
import lenny.shared.generated.resources.provider_setup_add_range
import lenny.shared.generated.resources.provider_setup_end
import lenny.shared.generated.resources.provider_setup_remove
import lenny.shared.generated.resources.provider_setup_start
import lenny.shared.generated.resources.provider_setup_time_separator
import lenny.shared.generated.resources.upload_document_icon
import lenny.shared.generated.resources.visible_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.ProfileSubScreenScaffold
import org.lenny.project.profile.components.SaveButton
import org.lenny.project.profile.domain.ProfileEvidence
import org.lenny.project.profile.domain.ProfileVerification
import org.lenny.project.setup.components.TimePicker
import org.lenny.project.setup.domain.model.ProviderPreviousWork
import org.lenny.project.setup.domain.model.ProviderQualification
import org.lenny.project.setup.domain.model.ProviderTimeRange
import org.lenny.project.setup.domain.model.ProviderWeekday
import org.lenny.project.setup.domain.model.ProviderWeeklyAvailability
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

/** Full-screen Working Hours editor reusing the existing availability TimePicker and logic. */
@Composable
internal fun ProviderWorkingHoursSubScreen(
    state: ProfileAccountUiState,
    controller: ProfileAccountController,
    onBack: () -> Unit
) {
    val section = state.availability
    val value = section.draft
    val editable = !section.isSaving

    fun change(updated: ProviderWeeklyAvailability) {
        controller.onEvent(ProfileAccountUiEvent.AvailabilityChanged(updated))
    }

    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_working_hours_title),
        subtitle = stringResource(Res.string.edit_profile_working_hours_subtitle),
        onBack = onBack,
        bottomBar = {
            SaveButton(
                isSaving = section.isSaving,
                enabled = section.isDirty,
                onSave = { controller.onEvent(ProfileAccountUiEvent.SaveAvailability) }
            )
        }
    ) {
        ProfileSectionStatus(section) {
            controller.onEvent(ProfileAccountUiEvent.Retry)
        }

        if (value != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = surface,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.profile_available),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = value.available,
                        onCheckedChange = { change(value.copy(available = it)) },
                        enabled = editable
                    )
                }
            }

            ProviderWeekday.entries.forEach { day ->
                val dayRanges = value.ranges.withIndex().filter { it.value.dayOfWeek == day }
                val dayEnabled = dayRanges.isNotEmpty()

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(day.resource()),
                                style = MaterialTheme.typography.titleMedium,
                                color = text,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = dayEnabled,
                                onCheckedChange = { enabled ->
                                    val updatedRanges = if (enabled) {
                                        value.ranges + ProviderTimeRange(
                                            dayOfWeek = day,
                                            startTime = "09:00",
                                            endTime = "17:00"
                                        )
                                    } else {
                                        value.ranges.filterNot { it.dayOfWeek == day }
                                    }
                                    change(value.copy(ranges = updatedRanges))
                                },
                                enabled = editable && (dayEnabled || value.ranges.size < 100)
                            )
                        }

                        if (dayEnabled) {
                            dayRanges.forEach { indexed ->
                                val index = indexed.index
                                val range = indexed.value

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TimePicker(
                                        value = range.startTime,
                                        label = stringResource(Res.string.provider_setup_start),
                                        onChange = { time ->
                                            change(
                                                value.copy(
                                                    ranges = value.ranges.mapIndexed { i, r ->
                                                        if (i == index) r.copy(startTime = time) else r
                                                    }
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = editable
                                    )
                                    Text(
                                        text = stringResource(Res.string.provider_setup_time_separator),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText
                                    )
                                    TimePicker(
                                        value = range.endTime,
                                        label = stringResource(Res.string.provider_setup_end),
                                        onChange = { time ->
                                            change(
                                                value.copy(
                                                    ranges = value.ranges.mapIndexed { i, r ->
                                                        if (i == index) r.copy(endTime = time) else r
                                                    }
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = editable
                                    )
                                    IconButton(
                                        onClick = {
                                            change(
                                                value.copy(
                                                    ranges = value.ranges.filterIndexed { i, _ -> i != index }
                                                )
                                            )
                                        },
                                        enabled = editable
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.delete_icon),
                                            contentDescription = stringResource(Res.string.provider_setup_remove),
                                            tint = if (editable) secondaryText else secondaryText.copy(alpha = 0.38f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    change(
                                        value.copy(
                                            ranges = value.ranges + ProviderTimeRange(
                                                dayOfWeek = day,
                                                startTime = "09:00",
                                                endTime = "17:00"
                                            )
                                        )
                                    )
                                },
                                enabled = editable && value.ranges.size < 100,
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = primary)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.add_icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.provider_setup_add_range))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProviderCvResumeSubScreen(
    cvDocument: ProfileEvidence?,
    verificationSection: ProfileSection<ProfileVerification>,
    isBusy: Boolean,
    onViewCv: () -> Unit,
    onReplaceCv: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_cv_title),
        subtitle = stringResource(Res.string.edit_profile_cv_subtitle),
        onBack = onBack
    ) {
        ProfileSectionStatus(verificationSection, onRetry)

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(tealTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.document_icon_2),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(Res.string.edit_profile_professional_cv),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                        Text(
                            text = cvDocument?.fileName ?: stringResource(Res.string.edit_profile_no_cv_uploaded),
                            fontSize = 12.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (cvDocument != null) {
                    HorizontalDivider(color = border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isBusy, onClick = onViewCv)
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.visible_icon),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.edit_profile_view_document),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = primary
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onReplaceCv,
            enabled = !isBusy,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.upload_document_icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.edit_profile_replace_cv),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = stringResource(Res.string.edit_profile_supported_pdf),
            fontSize = 12.sp,
            color = secondaryText
        )
    }
}

@Composable
internal fun ProviderQualificationsSubScreen(
    certificates: List<ProfileEvidence>,
    qualifications: List<ProviderQualification>,
    verificationSection: ProfileSection<ProfileVerification>,
    isBusy: Boolean,
    onViewCertificate: (ProfileEvidence) -> Unit,
    onAddCertificate: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_qualifications_title),
        subtitle = stringResource(Res.string.edit_profile_qualifications_subtitle),
        onBack = onBack
    ) {
        ProfileSectionStatus(verificationSection, onRetry)

        if (certificates.isEmpty() && qualifications.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = surface,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(Res.string.edit_profile_not_provided),
                    fontSize = 13.sp,
                    color = secondaryText,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            qualifications.forEach { qual ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(tealTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.certificate_icon),
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = qual.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val details = listOfNotNull(
                                qual.issuer.takeIf { it.isNotBlank() },
                                qual.awardedYear?.toString()
                            ).joinToString(" · ")
                            if (details.isNotBlank()) {
                                Text(
                                    text = details,
                                    fontSize = 12.sp,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            certificates.forEach { cert ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(tealTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.certificate_icon),
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = cert.fileName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(Res.string.edit_profile_pdf_document),
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                            }
                        }
                        HorizontalDivider(color = border)
                        Text(
                            text = stringResource(Res.string.edit_profile_view_document),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = primary,
                            modifier = Modifier.clickable(enabled = !isBusy) { onViewCertificate(cert) }
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onAddCertificate,
            enabled = !isBusy,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                text = stringResource(Res.string.edit_profile_add_certificate),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private sealed interface PortfolioGridItem {
    data class Work(val work: ProviderPreviousWork) : PortfolioGridItem
    data class Evidence(val evidence: ProfileEvidence) : PortfolioGridItem
}

@Composable
internal fun ProviderPortfolioSubScreen(
    previousWork: List<ProviderPreviousWork>,
    portfolioItems: List<ProfileEvidence>,
    verificationSection: ProfileSection<ProfileVerification>,
    isUploading: Boolean,
    uploadError: ProfileError?,
    isBusy: Boolean,
    onViewItem: (ProfileEvidence) -> Unit,
    onAddPhoto: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val combinedItems: List<PortfolioGridItem> = previousWork.map { PortfolioGridItem.Work(it) } +
        portfolioItems.map { PortfolioGridItem.Evidence(it) }

    ProfileSubScreenScaffold(
        title = stringResource(Res.string.edit_profile_portfolio_title),
        subtitle = stringResource(Res.string.edit_profile_portfolio_subtitle),
        onBack = onBack
    ) {
        ProfileSectionStatus(verificationSection, onRetry)
        uploadError?.let { ProfileFieldError(it) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.edit_profile_project_photos),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
            Text(
                text = stringResource(Res.string.edit_profile_photos_count, combinedItems.size),
                fontSize = 12.sp,
                color = secondaryText
            )
        }

        val rows = (combinedItems + null).chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { item ->
                    when (item) {
                        is PortfolioGridItem.Work -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = surface,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.1f)
                                            .background(softSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val imageUrl = item.work.imageUrl?.takeIf {
                                            it.startsWith("http://", ignoreCase = true) ||
                                                it.startsWith("https://", ignoreCase = true)
                                        }
                                        if (imageUrl != null) {
                                            Image(
                                                painter = rememberAsyncImagePainter(imageUrl),
                                                contentDescription = item.work.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(Res.drawable.add_photo_icon),
                                                contentDescription = null,
                                                tint = secondaryText,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.work.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        is PortfolioGridItem.Evidence -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = surface,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isBusy) { onViewItem(item.evidence) }
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.1f)
                                            .background(softSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.add_photo_icon),
                                            contentDescription = null,
                                            tint = secondaryText,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = item.evidence.fileName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        null -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, primary, RoundedCornerShape(12.dp))
                                    .background(surface)
                                    .clickable(enabled = !isBusy && !isUploading, onClick = onAddPhoto),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isUploading) {
                                    CircularProgressIndicator(
                                        color = primary,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.add_photo_icon),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(54.dp)
                                        )
                                        Text(
                                            text = stringResource(Res.string.edit_profile_add_photo),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
