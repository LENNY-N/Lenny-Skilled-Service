package org.lenny.project.setup

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.IdentitySection
import org.lenny.project.setup.components.PhotoSection
import org.lenny.project.setup.components.ProfilePage


// The state is deliberately owned by the flow, not individual pages, so going back keeps edits.
data class TimeRange(val start: String = "08:00 AM", val end: String = "05:00 PM")
data class DayAvailability(val enabled: Boolean, val ranges: List<TimeRange>)
data class Qualification(val title: String, val issuer: String)
data class PreviousWork(val title: String, val description: String)

@Composable
fun CustomerProfileSetupScreen(
    fullName: String, onNameChange: (String) -> Unit, phone: String,
    district: String, onDistrictChange: (String) -> Unit,
    language: String, onLanguageChange: (String) -> Unit,
    onPickPhoto: () -> Unit, onTakePhoto: () -> Unit,
    onBack: () -> Unit, onContinue: () -> Unit
) {
    ProfilePage(
        "Customer Profile Setup",
        "Set up your profile", onBack, "Continue", onContinue
    ) {
        Hint("Tell us a little about yourself to get started.")
        IdentitySection(
            fullName,
            onNameChange,
            phone,
            district,
            onDistrictChange,
            language,
            onLanguageChange,
            false
        )
        Spacer(Modifier.height(8.dp))
        PhotoSection(onPickPhoto, onTakePhoto)
        Hint("Profile photos are optional and can be updated anytime in account settings.")
    }
}
