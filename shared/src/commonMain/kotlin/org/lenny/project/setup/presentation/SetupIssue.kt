package org.lenny.project.setup.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.setup.domain.model.SetupRequestException

data class SetupIssue(
    val field: String,
    val resource: StringResource? = null,
    val message: String? = null
)

internal fun SetupRequestException.issues(): List<SetupIssue> {
    val fields = fieldErrors.flatMap { (field, messages) -> messages.map { SetupIssue(field, message = it) } }
    if (fields.isNotEmpty()) return fields
    val description = detail?.takeIf(String::isNotBlank) ?: title?.takeIf(String::isNotBlank)
    return listOf(if (description != null) SetupIssue("", message = description) else SetupIssue("", resource = when (statusCode) {
        401, 403 -> Res.string.setup_error_session
        413 -> Res.string.setup_error_file_large
        400, 422 -> Res.string.setup_error_request_invalid
        409 -> Res.string.setup_error_conflict
        else -> Res.string.setup_error_request_failed
    }))
}

@Composable
fun setupIssueText(issue: SetupIssue): String {
    val message = issue.resource?.let { stringResource(it) } ?: issue.message.orEmpty()
    if (issue.resource != null || issue.field.isBlank()) return message
    val work = Regex("previousWork\\[(\\d+)]\\.(.+)").matchEntire(issue.field)
    val label = if (work != null) {
        val part = when (work.groupValues[2]) {
            "description" -> stringResource(Res.string.setup_field_description)
            "title" -> stringResource(Res.string.setup_field_title)
            else -> work.groupValues[2]
        }
        stringResource(Res.string.setup_field_previous_work, work.groupValues[1].toInt() + 1, part)
    } else {
        val labelResource = when (issue.field) {
            "fullName" -> Res.string.setup_field_name
            "email" -> Res.string.setup_field_email
            "phone" -> Res.string.setup_field_phone
            "professionalDescription" -> Res.string.setup_field_bio
            "pricingSummary" -> Res.string.setup_field_pricing
            "serviceArea", "serviceAreaId" -> Res.string.setup_field_district
            "categories", "categoryIds" -> Res.string.setup_field_categories
            "preferredLanguage" -> Res.string.setup_field_language
            else -> null
        }
        labelResource?.let { stringResource(it) } ?: issue.field
    }
    return stringResource(Res.string.setup_field_error, label, message)
}

@Composable
fun SetupIssues(issues: List<SetupIssue>, autoScroll: Boolean = false) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(issues, autoScroll) {
        if (autoScroll && issues.isNotEmpty()) requester.bringIntoView()
    }
    issues.forEachIndexed { index, issue ->
        Text(setupIssueText(issue), color = MaterialTheme.colorScheme.error,
            modifier = if (index == 0) Modifier.bringIntoViewRequester(requester) else Modifier)
    }
}
