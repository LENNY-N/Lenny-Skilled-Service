package org.lenny.project.setup.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.setup_gender
import lenny.shared.generated.resources.setup_gender_female
import lenny.shared.generated.resources.setup_gender_male
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
fun GenderField(
    selected: Gender?,
    onSelected: (Gender) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isRequired: Boolean = true
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.setup_gender),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
            if (isRequired) {
                Text(
                    text = "*",
                    fontSize = 12.sp,
                    color = errorRed
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GenderOptionButton(
                label = stringResource(Res.string.setup_gender_male),
                selected = selected == Gender.MALE,
                enabled = enabled,
                onClick = { onSelected(Gender.MALE) },
                modifier = Modifier.weight(1f)
            )
            GenderOptionButton(
                label = stringResource(Res.string.setup_gender_female),
                selected = selected == Gender.FEMALE,
                enabled = enabled,
                onClick = { onSelected(Gender.FEMALE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GenderOptionButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(pillShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = pillShape,
        color = if (selected) tealTint else softSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) primary else border
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) primary else text
            )
        }
    }
}
