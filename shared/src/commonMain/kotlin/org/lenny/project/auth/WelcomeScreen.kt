package org.lenny.project.auth


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.arrow
import lenny.shared.generated.resources.main_logo
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.primary
import org.lenny.project.theme.background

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
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(57.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
//            Box(
//                modifier = Modifier
//                    .size(28.dp)
//                    .background(
//                        color = primary,
//                        shape = RoundedCornerShape(5.dp)
//                    ),
//                contentAlignment = Alignment.Center
//            ) {
//                Text(
//                    text = "L",
//                    color = surface,
//                    fontWeight = FontWeight.Bold
//                )
//            }
            Image(
                painter = painterResource(Res.drawable.main_logo),
                "main logo",
                modifier= Modifier.size(28.dp)
            )

            Spacer(Modifier.width(10.dp))

            Text(
                text = "Service Onboarding",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = text
            )
        }

        HorizontalDivider(color = border)

        Row(modifier=Modifier,
            verticalAlignment = Alignment.CenterVertically){
            Image(painter = painterResource(Res.drawable.arrow),"Arrow")
            Spacer(modifier.height(4.dp))
            Text(
                text = "Roles",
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
                text = "Welcome",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Spacer(Modifier.height(9.dp))

            Text(
                text = "Create an account or log in to continue.",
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
                label = "Create Account",
                showArrow = true,
                onClick = onCreateAccount
            )

            AuthButton(
                label = "Log In",
                outlined = true,
                onClick = onLogin
            )
        }
    }
}
