package org.lenny.project.home.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.ai_icon
import lenny.shared.generated.resources.chooe_self_icon
import org.lenny.project.theme.background
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text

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
