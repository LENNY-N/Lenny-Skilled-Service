package org.lenny.project.messaging.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.messaging.presentation.ChatMessageUi
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@Composable
fun MessageBubble(
    message: ChatMessageUi,
    modifier: Modifier = Modifier
) {
    val alignment = if (message.isMine) Alignment.End else Alignment.Start
    val bubbleColor = if (message.isMine) primary else softSurface
    val contentColor = if (message.isMine) MaterialTheme.colorScheme.onPrimary else text
    val shape = if (message.isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(horizontalAlignment = alignment) {
            Surface(
                shape = shape,
                color = bubbleColor,
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Text(
                    text = message.body,
                    color = contentColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            if (message.formattedTime.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = message.formattedTime,
                    color = secondaryText,
                    fontSize = 11.sp
                )
            }
        }
    }
}
