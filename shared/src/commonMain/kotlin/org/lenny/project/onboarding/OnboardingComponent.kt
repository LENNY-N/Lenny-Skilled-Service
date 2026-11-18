package org.lenny.project.onboarding

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.onboarding_next_arrow


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.arrow
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary



@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = primary,
            contentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 3.dp
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier=Modifier.width(10.dp))
            Icon(
               painter = painterResource(Res.drawable.arrow),
                contentDescription = stringResource(Res.string.onboarding_next_arrow)
            )
        }

    }
}

@Composable
fun PageIndicator(
    totalPages: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalPages) { index ->
            Box(
                modifier = Modifier
                    .height(5.dp)
                    .width(if (index == currentPage) 22.dp else 6.dp)
                    .background(
                        color = if (index == currentPage)
                            primary
                        else Color(0xFFDDE5E2),
                        shape = RoundedCornerShape(50)
                    )
            )
        }
    }
}
