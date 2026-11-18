package org.lenny.project.auth.presentation.welcome

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_arrow
import lenny.shared.generated.resources.auth_create_an_account_or_log_in_to_continue
import lenny.shared.generated.resources.auth_roles
import lenny.shared.generated.resources.auth_welcome
import lenny.shared.generated.resources.login_create_account
import lenny.shared.generated.resources.login_title


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.arrow
import lenny.shared.generated.resources.main_logo
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.components.AuthButton
import org.lenny.project.auth.components.LennyLogo
import org.lenny.project.theme.border
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.primary
import org.lenny.project.theme.background
import org.lenny.project.utils.TopBarInitial

@Composable
fun WelcomeScreen(
    onCreateAccount: () -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(background)
    ) {
        TopBarInitial(Modifier)

        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.arrow),
                stringResource(Res.string.auth_arrow),
                modifier = Modifier.size(12.dp).rotate(180f),
                tint = secondaryText
            )
            Spacer(modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.auth_roles),
                modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(16.dp),
                fontSize = 13.sp,
                color = text
            )
        }


        Spacer(Modifier.height(28.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LennyLogo()

            Spacer(Modifier.height(23.dp))

            Text(
                text = stringResource(Res.string.auth_welcome),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Spacer(Modifier.height(9.dp))

            Text(
                text = stringResource(Res.string.auth_create_an_account_or_log_in_to_continue),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = secondaryText
            )
        }

        Spacer(Modifier.height(145.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuthButton(
                label = stringResource(Res.string.login_create_account),
                showArrow = true,
                onClick = onCreateAccount
            )

            AuthButton(
                label = stringResource(Res.string.login_title),
                outlined = true,
                onClick = onLogin
            )
        }
    }
}
