package org.lenny.project.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import kotlin.collections.plus


@Composable
fun ProfileSetupFlow(
    isProvider: Boolean,
    verifiedPhone: String,
    onBackToAuth: () -> Unit,
    onComplete: () -> Unit,
    onPickProfilePhoto: () -> Unit = {},
    onTakeProfilePhoto: () -> Unit = {},
    onPickDocument: () -> Unit = {},
    onPickCv: () -> Unit = {},
    onPickQualificationDocument: () -> Unit = {},
    onPickWorkPhoto: () -> Unit = {}
) {
    var page by remember { mutableIntStateOf(0) }
    var fullName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("Bole / Megenagna") }
    var language by remember { mutableStateOf("English") }
    var skills by remember { mutableStateOf(listOf("Pipe Installation", "Leak Detection")) }
    var price by remember { mutableStateOf("450") }
    var bio by remember { mutableStateOf("") }
    var verificationType by remember { mutableStateOf("Government ID") }
    var availableForJobs by remember { mutableStateOf(true) }
    var days by remember {
        mutableStateOf((0..6).map { index ->
            DayAvailability(index != 6, listOf(TimeRange()))
        })
    }
    var qualifications by remember { mutableStateOf(listOf<Qualification>()) }
    var work by remember { mutableStateOf(listOf<PreviousWork>()) }
    var qualificationTitle by remember { mutableStateOf("") }
    var qualificationIssuer by remember { mutableStateOf("") }
    var workTitle by remember { mutableStateOf("") }
    var workDescription by remember { mutableStateOf("") }
    var showQualificationForm by remember { mutableStateOf(false) }
    var showWorkForm by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("Plumbing") }
    when {
        !isProvider -> CustomerProfileSetupScreen(
            fullName = fullName, onNameChange = { fullName = it },
            phone = verifiedPhone,
            district = district, onDistrictChange = { district = it },
            language = language, onLanguageChange = { language = it },
            onPickPhoto = onPickProfilePhoto, onTakePhoto = onTakeProfilePhoto,
            onBack = onBackToAuth, onContinue = onComplete
        )

        page == 0 -> ProviderProfileSetUpScreen(
            fullName = fullName, onNameChange = { fullName = it },
            phone = verifiedPhone,
            district = district, onDistrictChange = { district = it },
            language = language, onLanguageChange = { language = it },
            skills = skills, onSkillsChange = { skills = it },
            price = price, onPriceChange = { price = it },
            bio = bio, onBioChange = { bio = it },
            onPickPhoto = onPickProfilePhoto, onTakePhoto = onTakeProfilePhoto,
            onBack = onBackToAuth, onContinue = { page = 1 }, onCategoryChanged = {},
            category = category
        )

        page == 1 -> ProviderVerificationScreen(
            selectedDocumentType = verificationType,
            onDocumentTypeChange = { verificationType = it },
            onPickDocument = onPickDocument,
            onBack = { page = 0 },
            onContinue = { page = 2 }
        )

        page == 2 -> ProviderAvailabilityScreen(
            availableForJobs = availableForJobs,
            onAvailableForJobsChange = { availableForJobs = it },
            days = days, onDaysChange = { days = it },
            onBack = { page = 1 }, onContinue = { page = 3 }
        )

        else -> ProviderExperienceScreen(
            qualifications = qualifications,
            onRemoveQualification = { index ->
                qualifications = qualifications.filterIndexed { i, _ -> i != index }
            },
            work = work,
            onRemoveWork = { index -> work = work.filterIndexed { i, _ -> i != index } },
            onPickCv = onPickCv,
            onPickQualificationDocument = onPickQualificationDocument,
            onPickWorkPhoto = onPickWorkPhoto,
            onAddQualification = { showQualificationForm = true },
            onAddWork = { showWorkForm = true },
            onBack = { page = 2 },
            onContinue = onComplete
        )
    }

    if (showQualificationForm) {
        AlertDialog(
            onDismissRequest = { showQualificationForm = false },
            title = { Text("Add qualification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        qualificationTitle,
                        { qualificationTitle = it },
                        label = { Text("Qualification") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        qualificationIssuer,
                        { qualificationIssuer = it },
                        label = { Text("Issuing institution") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (qualificationTitle.isNotBlank()) {
                        qualifications =
                            qualifications + Qualification(qualificationTitle, qualificationIssuer)
                        qualificationTitle = ""; qualificationIssuer = ""; showQualificationForm =
                            false
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQualificationForm = false
                }) { Text("Cancel") }
            }
        )
    }
    if (showWorkForm) {
        AlertDialog(
            onDismissRequest = { showWorkForm = false },
            title = { Text("Add previous work") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        workTitle,
                        { workTitle = it },
                        label = { Text("Project title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        workDescription,
                        { workDescription = it },
                        label = { Text("Description") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (workTitle.isNotBlank()) {
                        work = work + PreviousWork(workTitle, workDescription)
                        workTitle = ""; workDescription = ""; showWorkForm = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showWorkForm = false }) { Text("Cancel") } }
        )
    }
}
