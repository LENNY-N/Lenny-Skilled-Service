package org.lenny.project.setup.components

import org.lenny.project.utils.localizedOptionLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@Composable
fun SelectChips(
    options: List<String>,
    selected: Set<String>,
    enabled: Boolean = true,
    onChanged: (Set<String>) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        options.forEach { choice ->
            val active = choice in selected

            Row(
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
                    .clickable(enabled = enabled) {
                        onChanged(
                            if (active) selected - choice
                            else selected + choice
                        )
                    }
                    .padding(
                        horizontal = 10.dp,
                        vertical = 8.dp
                    )
            ) {
                Text(
                    text = localizedOptionLabel(choice),
                    fontSize = 12.sp,
                    color = if (active) Color.White else text
                )
            }
        }
    }
}
