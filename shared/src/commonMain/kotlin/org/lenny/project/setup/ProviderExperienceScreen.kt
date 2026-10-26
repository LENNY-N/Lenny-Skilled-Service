package org.lenny.project.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text


@Composable
fun ProviderExperienceScreen(
    qualifications: List<Qualification>,
    onRemoveQualification: (Int) -> Unit,
    work: List<PreviousWork>,
    onRemoveWork: (Int) -> Unit,
    onPickCv: () -> Unit,
    onPickQualificationDocument: () -> Unit,
    onPickWorkPhoto: () -> Unit,
    onAddQualification: () -> Unit,
    onAddWork: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    ProfilePage(
        "Provider Profile Setup",
        "Experience & Qualifications",
        onBack,
        "Continue  →",
        onContinue
    ) {
        Hint("Showcase your background, trade credentials, and past work to establish trust with local clients in Addis Ababa.")
        Section(
            "CV / Resume",
            "Upload your CV or resume to highlight work experience and professional expertise."
        )
        OutlinedButton(
            onClick = onPickCv,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(9.dp)
        ) {
            Text("▧  Upload CV / Resume", color = primary)
        }
        Hint("PDF recommended. Attached documents should be validated by your backend.")
        Section(
            "Certifications & Qualifications",
            "Add relevant professional certificates, training, or trade qualifications."
        )
        OutlinedButton(
            onClick = onAddQualification,
            modifier = Modifier.fillMaxWidth()
        ) { Text("+ Add Qualification", color = primary) }
        qualifications.forEachIndexed { index, item ->
            Column(
                Modifier.fillMaxWidth().background(surface, cardShape)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                        Hint(item.issuer)
                    }
                    TextButton(onClick = { onRemoveQualification(index) }) {
                        Text(
                            "Remove",
                            color = primary
                        )
                    }
                }
                TextButton(onClick = onPickQualificationDocument) {
                    Text(
                        "▧ Attach Document",
                        color = primary
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Section(
            "Previous Work",
            "Showcase examples that demonstrate experience and craftsmanship."
        )
        OutlinedButton(
            onClick = onAddWork,
            modifier = Modifier.fillMaxWidth()
        ) { Text("+ Add Previous Work", color = primary) }
        work.forEachIndexed { index, item ->
            Column(
                Modifier.fillMaxWidth().background(surface, cardShape)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                        Hint(item.description)
                    }
                    TextButton(onClick = { onRemoveWork(index) }) {
                        Text(
                            "Remove",
                            color = primary
                        )
                    }
                }
                TextButton(onClick = onPickWorkPhoto) {
                    Text(
                        "▧ Add Work Photo",
                        color = primary
                    )
                }
            }
        }
        TextButton(
            onClick = onContinue,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Skip for Now", color = secondaryText) }
    }
}
