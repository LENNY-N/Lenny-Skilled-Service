package org.lenny.project.setup

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.camera_icon
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.image_icon
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.phone_icon
import lenny.shared.generated.resources.second_camera_icon
import lenny.shared.generated.resources.verified_inline_status
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.CardShape
import org.lenny.project.auth.maskPhoneNumber
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

// Import your existing TopBar here if it's in a different package.


val cardShape = RoundedCornerShape(12.dp)

// The state is deliberately owned by the flow, not individual pages, so going back keeps edits.
data class TimeRange(val start: String = "08:00 AM", val end: String = "05:00 PM")
data class DayAvailability(val enabled: Boolean, val ranges: List<TimeRange>)
data class Qualification(val title: String, val issuer: String)
data class PreviousWork(val title: String, val description: String)

@Composable
fun ProfilePage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    buttonText: String,
    onContinue: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().background(background).statusBarsPadding()) {
        TopBar(title = title, onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                subtitle,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = text,
                lineHeight = 27.sp
            )
            content()
        }
        HorizontalDivider(color = border)
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                .height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = primary)
        ) { Text(buttonText) }
    }
}

@Composable
fun Hint(message: String) {
    Text(
        message,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = secondaryText
    )
}

@Composable
fun Section(title: String, description: String? = null) {
    Text(
        title,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = text
    )
    if (description != null) Hint(description)
}

@Composable
private fun TextEntry(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    singleLine: Boolean = true,
    numeric: Boolean = false,
    isRequired: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {

        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
            if (isRequired) {
                Text(
                    "*",
                    fontSize = 12.sp,
                    color = errorRed
                )
            }
        }
        OutlinedTextField(
            value = value, onValueChange = onChange,
            singleLine = singleLine, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primary,
                unfocusedBorderColor = border,
                focusedContainerColor = surface,
                unfocusedContainerColor = surface
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.person_icon),
                    "person icon",
                    tint = text_black
                )

            }
        )
    }
}

@Composable
private fun SelectChips(
    options: List<String>,
    selected: Set<String>,
    onChanged: (Set<String>) -> Unit
) {
    // Horizontal scrolling keeps the chips usable even on narrow devices.
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        options.chunked(3).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                group.forEach { choice ->
                    val active = choice in selected
                    Box(
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (active) primary else border,
                                RoundedCornerShape(7.dp)
                            )
                            .background(
                                if (active) primary else softSurface,
                                RoundedCornerShape(7.dp)
                            )
                            .clickable { onChanged(if (active) selected - choice else selected + choice) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            choice,
                            fontSize = 12.sp,
                            color = if (active) Color.White else text
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictPicker(
    district: String,
    onChange: (String) -> Unit,
    provider: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        "Bole / Megenagna",
        "Bole",
        "Kirkos",
        "Yeka",
        "Nifas Silk",
        "Arada",
        "Lideta",
        "Kolfe Keranio",
        "Akaki Kality"
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Section(
            if (provider) "Primary Operating District" else "General Location / Area",
            "Choose the Addis Ababa area closest to you."
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically)
                {
                    Icon(
                        painter = painterResource(Res.drawable.location_icon),
                        "location icon",
                        modifier = Modifier.size(20.dp)

                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        district,
                        color = text,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start
                    )
                    Icon(
                        painter = painterResource(Res.drawable.dropdown_icon),
                        "drop down icon",
                        tint = text_gray
                    )
                }

            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = { onChange(option); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun LanguagePicker(value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Section("Preferred Language", "Choose the language you prefer for communication.")
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf("English" to "English", "አማርኛ" to "Amharic").forEach { (name, sub) ->
                val active = value == name
                Column(
                    Modifier.weight(1f).border(1.dp, if (active) primary else border, cardShape)
                        .background(if (active) tealTint else softSurface, cardShape)
                        .clickable { onChange(name) }.padding(12.dp)
                ) {
                    Text(
                        name + if (active) "  ✓" else "",
                        color = text,
                        fontWeight = FontWeight.SemiBold
                    )
                    Hint(sub)
                }
            }
        }
    }
}

@Composable
private fun PhotoSection(onPickPhoto: () -> Unit, onTakePhoto: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Section("Add a profile photo", "Help service providers recognize who they're working with.")
        Column(
            Modifier.fillMaxWidth().background(surface, cardShape).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(94.dp).background(softSurface, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.image_icon),
                    "image icon",
                    modifier = Modifier.align(
                        Alignment.Center
                    ).size(52.dp)
                )
                Icon(
                    painterResource(Res.drawable.second_camera_icon),
                    "camera icon",
                    modifier = Modifier.align(
                        Alignment.BottomEnd
                    ).size(24.dp),
                    tint = Color.Unspecified

                )
            }
            OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(Res.drawable.camera_icon),
                        "camera icon",
                        modifier = Modifier.size(12.dp),
                        tint = primary

                    )
                    Spacer(modifier= Modifier.width(5.dp))
                    Text("Upload Picture", color = text_black)
                }

            }
            Hint("PNG, JPG up to 5MB. Good lighting and a clear, friendly face are recommended.")
        }
        TextButton(
            onClick = { /* Skipping simply keeps the current profile picture empty. */ },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Skip for Now", color = primary)
        }
    }
}

@Composable
private fun IdentitySection(
    fullName: String,
    onNameChange: (String) -> Unit,
    phone: String,
    district: String,
    onDistrictChange: (String) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    provider: Boolean
) {
    Column(
        Modifier.background(surface, cardShape).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextEntry("Full Name ", isRequired = true, value = fullName, onChange = onNameChange)
        Hint("Name should be the same as on your official identification.")
        Text("Phone Number", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(softSurface)
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.call_icon),
                "call icon",
                modifier = Modifier.size(24.dp),
                tint = Color.Unspecified
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = phone,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    fontSize = 14.sp
                )
            }

            Icon(
                painter = painterResource(Res.drawable.verified_inline_status),
                "verified icon",
                modifier = Modifier.size(24.dp),
                tint = Color.Unspecified
            )
        }
        DistrictPicker(district, onDistrictChange, provider)
        LanguagePicker(language, onLanguageChange)
    }
}

@Composable
fun CustomerProfileSetupScreen(
    fullName: String, onNameChange: (String) -> Unit, phone: String,
    district: String, onDistrictChange: (String) -> Unit,
    language: String, onLanguageChange: (String) -> Unit,
    onPickPhoto: () -> Unit, onTakePhoto: () -> Unit,
    onBack: () -> Unit, onContinue: () -> Unit
) {
    ProfilePage("Customer Profile Setup", "Set up your profile", onBack, "Continue", onContinue) {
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

@Composable
fun ProviderProfessionalScreen(
    fullName: String, onNameChange: (String) -> Unit, phone: String,
    district: String, onDistrictChange: (String) -> Unit,
    language: String, onLanguageChange: (String) -> Unit,
    skills: Set<String>, onSkillsChange: (Set<String>) -> Unit,
    price: String, onPriceChange: (String) -> Unit, bio: String, onBioChange: (String) -> Unit,
    onPickPhoto: () -> Unit, onTakePhoto: () -> Unit,
    onBack: () -> Unit, onContinue: () -> Unit
) {
    ProfilePage(
        "Provider Profile Setup",
        "Set up your professional profile",
        onBack,
        "Continue  →",
        onContinue
    ) {
        Hint("Tell customers about the skilled services you provide in Addis Ababa.")
        IdentitySection(
            fullName,
            onNameChange,
            phone,
            district,
            onDistrictChange,
            language,
            onLanguageChange,
            true
        )
        PhotoSection(onPickPhoto, onTakePhoto)
        HorizontalDivider(color = border)
        Section("Service Expertise & Skills")
        Section("Marketplace Category")
        Text(
            "♧ Plumbing & Pipefitting",
            modifier = Modifier.fillMaxWidth().background(surface, cardShape).padding(14.dp),
            color = text
        )
        Section("Professional Specializations", "Select the services you offer.")
        SelectChips(
            listOf(
                "Pipe Installation",
                "Leak Detection",
                "Water Heater Repair",
                "Emergency Drainage",
                "Fixture Repair",
                "Other"
            ), skills, onSkillsChange
        )
        Section("Years in Active Practice")
        var experience by remember { mutableStateOf("3–5 yrs") }
        SelectChips(
            listOf("1–2 yrs", "3–5 yrs", "5–9 yrs", "10+ yrs"),
            setOf(experience)
        ) { experience = it.lastOrNull() ?: experience }
        HorizontalDivider(color = border)
        Section("Service Coverage & Rates")
        Section("Districts You Can Travel To")
        var coverage by remember { mutableStateOf(setOf("Bole", "Kirkos", "Yeka")) }
        SelectChips(
            listOf(
                "Bole",
                "Kirkos",
                "Yeka",
                "Nifas Silk",
                "Arada",
                "Lideta",
                "All Addis Ababa"
            ), coverage
        ) { coverage = it }
        TextEntry("Base Inspection / Starting Rate (ETB)", price, onPriceChange, numeric = true)
        Hint("ⓘ Indicative estimate only. You can offer custom quotes after reviewing a job.")
        HorizontalDivider(color = border)
        Section("Professional Profile & Language")
        TextEntry("Service Overview (Bio)", bio, onBioChange, singleLine = false)
        Hint("Describe your expertise, reliability, and work experience.")
    }
}

@Composable
fun ProviderVerificationScreen(
    selectedDocumentType: String, onDocumentTypeChange: (String) -> Unit,
    onPickDocument: () -> Unit,
    onBack: () -> Unit, onContinue: () -> Unit
) {
    ProfilePage(
        "Provider Profile Setup",
        "Verify your profile",
        onBack,
        "Submit for Review  →",
        onContinue
    ) {
        Hint("Submit your verification information for review. Approved providers are trusted by customers.")
        Section(
            "Verification Documents",
            "Upload the identity or other documentation applicable to your business."
        )
        SelectChips(
            listOf("Government ID", "Kebele ID Card", "Valid Passport", "Renewed Driver's License"),
            setOf(selectedDocumentType)
        ) { onDocumentTypeChange(it.lastOrNull() ?: selectedDocumentType) }
        Column(
            Modifier.fillMaxWidth().background(surface, cardShape)
                .clickable(onClick = onPickDocument).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("▧", fontSize = 30.sp, color = primary)
            Text("Upload Document", fontWeight = FontWeight.SemiBold, color = primary)
            Hint("Supported: PDF, JPG and PNG. Maximum file size depends on server limits.")
        }
        // Your picker should update the attached document state after successful selection.
        Column(
            Modifier.fillMaxWidth().background(tealTint, cardShape).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                "♧ Data Protection & Governance",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = primary
            )
            Hint("Identity documents are sensitive. Send files only over secure connections, restrict access, and explain retention rules in your privacy policy.")
        }
        TextButton(
            onClick = onContinue,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Do This Later", color = text) }
    }
}

val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val timeOptions = listOf(
    "06:00 AM",
    "07:00 AM",
    "08:00 AM",
    "09:00 AM",
    "10:00 AM",
    "11:00 AM",
    "12:00 PM",
    "01:00 PM",
    "02:00 PM",
    "03:00 PM",
    "04:00 PM",
    "05:00 PM",
    "06:00 PM",
    "07:00 PM",
    "08:00 PM",
    "09:00 PM"
)


@Composable
fun TimePicker(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(4.dp)
        ) {
            Text(value + "  ⌄", fontSize = 11.sp, color = text)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }) {
            timeOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onChange(option); expanded = false })
            }
        }
    }
}
