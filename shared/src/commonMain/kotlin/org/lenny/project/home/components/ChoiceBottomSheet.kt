package org.lenny.project.home.components



import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.ai_icon
import lenny.shared.generated.resources.chooe_self_icon
import org.jetbrains.compose.resources.DrawableResource
import org.lenny.project.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartJobSheet(
    onDismiss: () -> Unit,
    onHelpMeChoose: () -> Unit,
    onChooseMyself: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = background,
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "How would you like to get started?",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )

            Text(
                "Choose how you want to describe the service you need.",
                fontSize = 12.sp,
                color = secondaryText
            )

            Spacer(Modifier.height(5.dp))

            StartChoice(
                icon = Res.drawable.ai_icon,
                title = "Help Me Choose",
                label = "AI-assisted",
                description = "Describe your problem and we'll help suggest the right service category.",
                onClick = onHelpMeChoose
            )

            StartChoice(
                icon = Res.drawable.chooe_self_icon,
                title = "Choose Myself",
                label = "Direct selection",
                description = "Select the service category and enter the details yourself.",
                onClick = onChooseMyself
            )
        }
    }
}

@Composable
 fun StartChoice(
    icon: DrawableResource,
    title: String,
    label: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tealTint),
            contentAlignment = Alignment.Center
        ) {
            JobIcon(icon, size = 24)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                fontSize = 14.sp,
                color = text,
                fontWeight = FontWeight.SemiBold
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    label,
                    modifier = Modifier.padding(
                        horizontal = 7.dp,
                        vertical = 3.dp
                    ),
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }

            Text(
                description,
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 16.sp
            )
        }

        Text(
            "›",
            fontSize = 22.sp,
            color = secondaryText
        )
    }
}
