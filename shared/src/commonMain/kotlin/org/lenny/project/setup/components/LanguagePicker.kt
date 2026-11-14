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
import androidx.compose.ui.semantics.semantics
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

@Composable
fun LanguagePicker(value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val languages = remember {
            listOf(
                "English" to "Default",
                "አማርኛ" to "Amharic"
            )
        }

        Section("Preferred Language",
            "Choose the language you prefer for communication.")
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf("English" to "Default", "አማርኛ" to "Amharic").forEach { (name, sub) ->
                val active = value == name
                Column(
                    Modifier.weight(1f)
                        .border(1.dp, if (active) primary else border, cardShape)
                        .background(if (active) tealTint else softSurface, cardShape)
                        .clickable { onChange(name) }
                        .padding(12.dp)
//                        .semantics(){
//                            active=active
//                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            name,
                            color = text,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (active) {
                            Icon(
                                painter = painterResource(Res.drawable.right_icon),
                                "right icon",
                                tint = primary
                            )
                        }
                    }

                    Hint(sub)
                }
            }
        }
    }
}
