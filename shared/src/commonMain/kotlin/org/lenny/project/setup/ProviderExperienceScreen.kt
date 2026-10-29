package org.lenny.project.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.add_icon
import lenny.shared.generated.resources.add_image_icon_2
import org.lenny.project.setup.components.CvUploadSection
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.PreviousWorkCard
import org.lenny.project.setup.components.QualificationCard
import org.lenny.project.setup.components.Section
import org.lenny.project.setup.components.SectionAddButton
import org.lenny.project.setup.components.cardShape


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
        "Continue",
        onContinue
    ) {
        Hint("Showcase your background, trade credentials, and past work to establish trust with local clients in Addis Ababa.")
        Section(
            "CV / Resume",
            "Upload your CV or resume to highlight work experience and professional expertise."
        )
        CvUploadSection { }
        Hint("ⓘ PDF recommended. Attached documents should be validated by your backend.")
        Section(
            "Certifications & Qualifications",
            "Add relevant professional certificates, training, or trade qualifications."
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Section(
                "Certifications & Qualifications",
                "Add relevant professional certificates, training, or trade qualifications."
            )

            SectionAddButton(
                label = "Add Qualification",
                icon = Res.drawable.add_icon,
                onClick = onAddQualification
            )

            qualifications.forEachIndexed { index, item ->
                QualificationCard(
                    title = item.title,
                    issuer = item.issuer,
                    issueYear = "", // Map to item.issueYear
                    hasDocument = true, // Map to document presence
                    onEdit = {
                        // Open qualification editor for index
                    },
                    onRemove = {
                        onRemoveQualification(index)
                    },
                    onViewDocument = {
                        // Open this qualification's document
                    }
                )
            }

            Spacer(Modifier.height(4.dp))

            Section(
                "Previous Work",
                "Show customers real examples of completed trade services and craftsmanship."
            )

            SectionAddButton(
                label = "Add Previous Work",
                icon = Res.drawable.add_image_icon_2,
                onClick = onAddWork
            )

            work.forEachIndexed { index, item ->
                PreviousWorkCard(
                    title = item.title,
                    description = item.description,
                    category = "", // Map to item.category
                    location = "", // Map to item.location
                    photo = null, // Map to an image Painter
                    photoCount = 0, // Map to item.photos.size
                    onEdit = {
                        // Open work editor for index
                    },
                    onRemove = {
                        onRemoveWork(index)
                    },
                    onPhotoClick = {
                        // Open photo gallery for this work
                    }
                )
            }
        }
        TextButton(
            onClick = onContinue,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Skip for Now", color = secondaryText) }
    }
}
