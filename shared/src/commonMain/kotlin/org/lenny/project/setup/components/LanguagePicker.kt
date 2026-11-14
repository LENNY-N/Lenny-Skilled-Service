package org.lenny.project.setup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

private data class LanguageOption(
    val code: String,
    val name: String,
    val description: String
)

@Composable
fun LanguagePicker(
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean = true,
    useLanguageCodes: Boolean = false
) {
    val languages = remember {
        listOf(
            LanguageOption("en", "English", "Default"),
            LanguageOption("am", "አማርኛ", "Amharic")
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Section(
            "Preferred Language",
            "Choose the language you prefer for communication."
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            languages.forEach { language ->

                val selectedValue = if (useLanguageCodes) {
                    language.code
                } else {
                    language.name
                }

                val active = value == selectedValue

                Column(
                    Modifier.weight(1f)
                        .border(
                            1.dp,
                            if (active) primary else border,
                            cardShape
                        )
                        .background(
                            if (active) tealTint else softSurface,
                            cardShape
                        )
                        .clickable(enabled = enabled) {
                            onChange(selectedValue)
                        }
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = language.name,
                            color = text,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (active) {
                            Icon(
                                painter = painterResource(
                                    Res.drawable.right_icon
                                ),
                                contentDescription = "Selected",
                                tint = primary
                            )
                        }
                    }

                    Hint(language.description)
                }
            }
        }
    }
}