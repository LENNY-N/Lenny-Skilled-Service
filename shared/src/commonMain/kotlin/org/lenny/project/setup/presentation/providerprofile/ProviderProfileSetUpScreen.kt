package org.lenny.project.setup.presentation.providerprofile

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.book_icon
import lenny.shared.generated.resources.document_icon
import lenny.shared.generated.resources.experience_icon
import lenny.shared.generated.resources.price_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.setup.components.CategoryPicker
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.IdentitySection
import org.lenny.project.setup.components.PhotoSection
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.setup.components.Section
import org.lenny.project.setup.components.SelectChips
import org.lenny.project.setup.components.SpecializationsInput
import org.lenny.project.setup.components.TextArea
import org.lenny.project.setup.components.TextEntry
import org.lenny.project.setup.rememberSetupViewModelStoreOwner
import org.lenny.project.theme.border
import org.lenny.project.theme.primary


@Composable
fun ProviderProfileSetUpScreen(
    fullName: String,
    onNameChange: (String) -> Unit,
    phone: String?,
    district: String,
    onDistrictChange: (String) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    skills: List<String>,
    onSkillsChange: (List<String>) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    bio: String, onBioChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    category: String,
    onCategoryChanged: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    profileViewModel: ProviderProfileSetupViewModel =
        viewModel(viewModelStoreOwner = rememberSetupViewModelStoreOwner()) {
            ProviderProfileSetupViewModel()
        }
) {
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    ProfilePage(
        "Provider Profile Setup",
        "Set up your professional profile",
        onBack,
        "Continue",
        onContinue
    ) {
        Hint("Tell customers about the skilled services you provide in Addis Ababa.")
//        IdentitySection(
//            fullName,
//            onNameChange,
//            phone,
//            district,
//            onDistrictChange,
//            language,
//            onLanguageChange,
//            true
//        )
//        PhotoSection(onPickPhoto, onTakePhoto)
        Hint("Profile photos are optional and can be updated anytime in account settings.")
        HorizontalDivider(color = border)
        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.experience_icon),
                "experience icon",
                tint = primary
            )
            Spacer(modifier = Modifier.width(5.dp))
            Section("Service Expertise & Skills")
        }
//        Section("Marketplace Category", textSize = 14)
        CategoryPicker(category, onCategoryChanged, provider = true)
//        Section("Professional Specializations", "Select the services you offer.")
//        SelectChips(
//            listOf(
//                "Pipe Installation",
//                "Leak Detection",
//                "Water Heater Repair",
//                "Emergency Drainage",
//                "Fixture Repair",
//                "Other"
//            ), skills, onSkillsChange
//        )

        SpecializationsInput(specializations = skills, onSpecializationsChange = onSkillsChange)
        Section("Years in Active Practice")
        SelectChips(
            listOf("1–2 yrs", "3–5 yrs", "5–9 yrs", "10+ yrs"),
            setOf(profileState.experience)
        ) { selection ->
            selection.lastOrNull()?.let {
                profileViewModel.onEvent(ProviderProfileSetupUiEvent.ExperienceChanged(it))
            }
        }
        HorizontalDivider(color = border)
        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(Res.drawable.book_icon), "map icon", tint = primary)
            Spacer(modifier = Modifier.width(5.dp))
            Section("Service Coverage & Rates")
        }
        Section("Districts You Can Travel To")
        SelectChips(
            listOf(
                "Bole",
                "Kirkos",
                "Yeka",
                "Nifas Silk",
                "Arada",
                "Lideta",
                "All Addis Ababa"
            ), profileState.coverage
        ) { profileViewModel.onEvent(ProviderProfileSetupUiEvent.CoverageChanged(it)) }
        TextEntry("Base Inspection / Starting Rate (ETB)", price, onPriceChange, numeric = true, has_leading_icon = true, icon = Res.drawable.price_icon)
        Hint("ⓘ Indicative estimate only. You can offer custom quotes after reviewing a job.")
        HorizontalDivider(color = border)
        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(Res.drawable.document_icon), "doc icon", tint = primary)
            Spacer(modifier = Modifier.width(5.dp))
            Section("Professional Profile & Language")
        }
        TextArea(
            "Service Overview (Bio)", bio, onBioChange,
            maxCharacters = 500
        )
        Hint("Describe your expertise, reliability, and work experience.")
    }
}

