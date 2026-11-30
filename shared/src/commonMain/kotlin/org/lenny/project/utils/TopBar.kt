package org.lenny.project.utils

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_main_logo
import lenny.shared.generated.resources.utils_service_onboarding
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.main_logo
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.text
import org.lenny.project.theme.text_black

@Composable
fun TopBarInitial(modifier: Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(57.dp)
                .padding(horizontal = 16.dp)
                .background(background),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Image(
                painter = painterResource(Res.drawable.main_logo),
                stringResource(Res.string.auth_main_logo),
                modifier = Modifier.size(28.dp)
            )

            Spacer(Modifier.width(10.dp))

            Text(
                text = stringResource(Res.string.utils_service_onboarding),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = text
            )

        }
        TopBarFadeDivider()
    }
}

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable BoxScope.() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth().background(background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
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

            if (trailingContent != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    trailingContent()
                }
            }
        }
        TopBarFadeDivider()
    }
}

@Composable
private fun TopBarFadeDivider() {
    HorizontalDivider(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        background,
                        background,
                        border.copy(alpha = 0.45f),
                        Color.Transparent
                    )
                )
            ),
        color = background
    )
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