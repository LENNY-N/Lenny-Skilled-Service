package org.lenny.project.setup.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.setup_complete_personal_info_subtitle
import lenny.shared.generated.resources.setup_complete_personal_info_title
import lenny.shared.generated.resources.setup_save_and_continue
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

/**
 * Temporary modal dialog shown only to existing accounts whose setup is complete
 * on the backend but are missing date of birth or gender.
 */
@Composable
fun MissingPersonalInfoDialog(
    dateOfBirth: String,
    gender: Gender?,
    dobError: StringResource?,
    genderError: StringResource?,
    submitError: String?,
    isSaving: Boolean,
    onDateOfBirthChanged: (String) -> Unit,
    onGenderChanged: (Gender) -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = surface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = stringResource(Res.string.setup_complete_personal_info_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(Res.string.setup_complete_personal_info_subtitle),
                    fontSize = 13.sp,
                    color = secondaryText
                )

                DateOfBirthField(
                    value = dateOfBirth,
                    onDateSelected = onDateOfBirthChanged,
                    enabled = !isSaving
                )
                dobError?.let { errorRes ->
                    Text(
                        text = stringResource(errorRes),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }

                GenderField(
                    selected = gender,
                    onSelected = onGenderChanged,
                    enabled = !isSaving
                )
                genderError?.let { errorRes ->
                    Text(
                        text = stringResource(errorRes),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }

                submitError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = Color.White
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.setup_save_and_continue),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    )
}
