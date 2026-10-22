package org.lenny.project.auth

import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.primary


import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.main_logo
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@Composable
fun AuthButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    showArrow: Boolean = false
) {
    val shape = RoundedCornerShape(10.dp)

    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = shape,
            border = BorderStroke(1.dp, Color(0xFF9CB7B4)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = org.lenny.project.theme.text
            )
        ) {
            Text(label, fontSize = 14.sp)
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = primary
            )
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun AuthTopBar(
    title: String,
    onBack: (() -> Unit)? = null
) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )

            if (onBack != null) {
                Text(
                    text = "‹",
                    fontSize = 32.sp,
                    color = text,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable(onClick = onBack)
                        .padding(horizontal = 20.dp)
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = border
        )
    }
}

@Composable
fun AuthHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold,
            color =text,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = subtitle,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color =secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AuthMethodItem(
    title: String,
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isGoogle: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(35.dp)
                .background(
                    if (isGoogle) Color.White
                    else softSurface,
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (isGoogle)
                    Color(0xFF4285F4)
                else primary
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = text
        )

        Text(
            text = "›",
            fontSize = 23.sp,
            color = secondaryText
        )
    }
}

@Composable
fun AuthDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = border
        )

        Text(
            text = "OR CONTINUE WITH",
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            color = secondaryText
        )

        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = border
        )
    }
}

@Composable
fun AuthFooter(
    prefix: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val text = buildAnnotatedString {
        withStyle(
            SpanStyle(color = secondaryText)
        ) {
            append("$prefix ")
        }

        withStyle(
            SpanStyle(
                color = primary,
                fontWeight = FontWeight.SemiBold
            )
        ) {
            append(action)
        }
    }

    Text(
        text = text,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    )
}

@Composable
fun LennyLogo(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(80.dp)
            .background(
                surface,
                RoundedCornerShape(15.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(Res.drawable.main_logo),
            "main logo",
            modifier= Modifier.size(60.dp)
        )
    }
}
