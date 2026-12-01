package org.lenny.project.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text

@Composable
fun ServiceFormLabel(
    title: String,
    subtitle: String? = null,
    trailing: String? = null,
    isRequired: Boolean=false
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(0.5f),
                horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    modifier = Modifier,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
                if(isRequired){
                    Text(
                        "*",
                        fontSize = 12.sp,
                        color = errorRed
                    )
                }
            }



            if (trailing != null) {
                Text(
                    text = trailing,
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }
        }

        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}
