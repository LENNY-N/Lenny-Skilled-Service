package org.lenny.project.setup.components

import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.verified_inline_status
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.CardShape
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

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
            label = "Full Name",
            isRequired = true,
            value = state.fullName,
            onChange = {
                onEvent(CustomerProfileSetupUiEvent.NameChanged(it))
            },
            has_leading_icon = true,
            icon = Res.drawable.person_icon
        )
        Hint("Name should be the same as on your official identification.")
        state.phone?.let { phone ->
            VerifiedPhoneField(phone)
        }

        DistrictPicker(
            district = state.district,
            onChange = {
                onEvent(CustomerProfileSetupUiEvent.DistrictChanged(it))
            },
            provider = false
        )

        LanguagePicker(
            value = state.language,
            onChange = {
                onEvent(CustomerProfileSetupUiEvent.LanguageChanged(it))
            }
        )

    }
}
@Composable
private fun VerifiedPhoneField(phone: String) {
    Text(
        text = "Phone Number",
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
        Icon(
            painter = painterResource(Res.drawable.call_icon),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = Color.Unspecified
        )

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
            contentDescription = "Verified",
            modifier = Modifier.size(24.dp),
            tint = Color.Unspecified
        )
    }
}