package org.lenny.project.auth.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_main_logo
import lenny.shared.generated.resources.auth_or_continue_with
import lenny.shared.generated.resources.auth_value_icon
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
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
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
                contentColor = text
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
            color = text,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = subtitle,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AuthMethodItem(
    title: String,
    symbol: DrawableResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isGoogle: Boolean = false,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            painter = painterResource(symbol),
            contentDescription = stringResource(Res.string.auth_value_icon, title),
            modifier = Modifier.size(35.dp),
            tint = Color.Unspecified

        )

        Spacer(Modifier.width(12.dp))

        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = text
        )

        if (isLoading) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = primary
            )
        } else {
            Text(
                text = "›",
                fontSize = 23.sp,
                color = secondaryText
            )
        }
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
            text = stringResource(Res.string.auth_or_continue_with),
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
            stringResource(Res.string.auth_main_logo),
            modifier = Modifier.size(60.dp)
        )
    }
}
