package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_skills_specializations
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.plumbing_icon
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderSkillsCard(
    skills: List<String>,
    modifier: Modifier = Modifier
) {
 ProviderInfoCard(modifier) {
        ProviderCardHeading(
            title = stringResource(Res.string.providers_skills_specializations),
            icon = Res.drawable.plumbing_icon
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            skills.forEach { skill ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(softSurface)
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = skill,
                        fontSize = 11.sp,
                        color = text
                    )
                }
            }
        }
    }
}
