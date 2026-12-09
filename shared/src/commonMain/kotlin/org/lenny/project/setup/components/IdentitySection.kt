package org.lenny.project.setup.components

import lenny.shared.generated.resources.provider_setup_email
import lenny.shared.generated.resources.provider_setup_name
import lenny.shared.generated.resources.provider_setup_phone
import lenny.shared.generated.resources.providers_verified
import lenny.shared.generated.resources.setup_name_should_be_the_same_as_on_your_official_identification
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.customer_districts_failed
import lenny.shared.generated.resources.customer_districts_empty
import lenny.shared.generated.resources.customer_districts_retry
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.verified_inline_status
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.CardShape
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiState
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.utils.components.ShimmerBox

@Composable
fun IdentitySection(
    state: CustomerProfileSetupUiState,
    onEvent: (CustomerProfileSetupUiEvent) -> Unit
) {
    Column(
        Modifier.background(surface, cardShape).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        TextEntry(
            label = stringResource(Res.string.provider_setup_name),
            isRequired = true,
            value = state.fullName,
            onChange = {
                onEvent(CustomerProfileSetupUiEvent.NameChanged(it))
            },
            has_leading_icon = true,
            icon = Res.drawable.person_icon,
            enabled = !state.isInteractionLocked
        )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "fullName" }, autoScroll = state.issues.firstOrNull()?.field == "fullName")

        Hint(stringResource(Res.string.setup_name_should_be_the_same_as_on_your_official_identification))

        if (!state.phoneProvidedByAuth) {
            TextEntry(
                label = stringResource(Res.string.provider_setup_phone),
                isRequired = false,
                value = state.phone.orEmpty(),
                onChange = {
                    onEvent(CustomerProfileSetupUiEvent.PhoneChanged(it))
                },
                has_leading_icon = true,
                icon = Res.drawable.call_icon,
                enabled = !state.isInteractionLocked,
                hasPrefix = true
            )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "phone" }, autoScroll = state.issues.firstOrNull()?.field == "phone")
        }
        if (!state.emailProvidedByAuth) {
            TextEntry(
                label = stringResource(Res.string.provider_setup_email),
                isRequired = false,
                value = state.email,
                onChange = {
                    onEvent(CustomerProfileSetupUiEvent.EmailChanged(it))
                },
                has_leading_icon = true,
                icon = Res.drawable.email_icon,
                enabled = !state.isInteractionLocked
            )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "email" }, autoScroll = state.issues.firstOrNull()?.field == "email")
        }
//        println(
//            "DEBUG UI email = '${state.email}', " +
//                    "loading = ${state.isLoading}, " +
//                    "error = ${state.errorMessage}"
//        )
        DistrictPicker(
            serviceArea = state.serviceArea,
            options = state.districtOptions,
            onChange = {
                onEvent(
                    CustomerProfileSetupUiEvent.DistrictChanged(it)
                )
            },
            enabled = !state.isInteractionLocked && !state.isLoadingDistricts &&
                !state.districtLoadFailed && state.districtOptions.isNotEmpty()
        )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "serviceAreaId" }, autoScroll = state.issues.firstOrNull()?.field == "serviceAreaId")

        when {
            state.isLoadingDistricts -> ShimmerBox(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(8.dp)
            )
            state.districtLoadFailed || state.districtOptions.isEmpty() -> {
                Text(stringResource(if (state.districtLoadFailed) {
                    Res.string.customer_districts_failed
                } else Res.string.customer_districts_empty))
                TextButton(
                    onClick = { onEvent(CustomerProfileSetupUiEvent.RetryDistrictsClicked) },
                    enabled = !state.isInteractionLocked
                ) { Text(stringResource(Res.string.customer_districts_retry)) }
            }
        }

        LanguagePicker(
            value = state.preferredLanguage.orEmpty(),
            onChange = {
                onEvent(
                    CustomerProfileSetupUiEvent.LanguageChanged(it)
                )
            },
            enabled = !state.isInteractionLocked,
            useLanguageCodes = true
        )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "preferredLanguage" }, autoScroll = state.issues.firstOrNull()?.field == "preferredLanguage")

        DateOfBirthField(
            value = state.dateOfBirth,
            onDateSelected = {
                onEvent(CustomerProfileSetupUiEvent.DateOfBirthChanged(it))
            },
            enabled = !state.isInteractionLocked
        )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "dateOfBirth" }, autoScroll = state.issues.firstOrNull()?.field == "dateOfBirth")

        GenderField(
            selected = state.gender,
            onSelected = {
                onEvent(CustomerProfileSetupUiEvent.GenderChanged(it))
            },
            enabled = !state.isInteractionLocked
        )
        org.lenny.project.setup.presentation.SetupIssues(state.issues.filter { it.field == "gender" }, autoScroll = state.issues.firstOrNull()?.field == "gender")

    }
}

@Composable
private fun VerifiedPhoneField(
    phone: String,
    isVerified: Boolean
) {
    Text(
        text = stringResource(Res.string.provider_setup_phone),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .height(50.dp)
            .background(softSurface)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isVerified) {
            Icon(
                painter = painterResource(
                    Res.drawable.verified_inline_status
                ),
                contentDescription = stringResource(Res.string.providers_verified),
                modifier = Modifier.size(24.dp),
                tint = Color.Unspecified
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = phone,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = text
        )

        Icon(
            painter = painterResource(
                Res.drawable.verified_inline_status
            ),
            contentDescription = stringResource(Res.string.providers_verified),
            modifier = Modifier.size(24.dp),
            tint = Color.Unspecified
        )
    }
}
