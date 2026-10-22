package org.lenny.project.auth

import org.lenny.project.theme.background


import androidx.compose.foundation.*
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
import org.lenny.project.theme.border
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.primary

@Composable
fun RoleSelectionScreen(
    onCustomerClick: () -> Unit,
    onProviderClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(90.dp))

        Text(
            text = "How would you like to use the app?",
            fontSize = 22.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = text
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Choose the option that best describes you.",
            fontSize = 13.sp,
            color = secondaryText
        )

        Spacer(Modifier.height(32.dp))

        RoleCard(
            symbol = "☷",
            label = "Customer",
            title = "I need a service",
            description = "Find skilled providers or post a job and receive proposals.",
            bottomText = "Get quotes & verified trades",
            onClick = onCustomerClick
        )

        Spacer(Modifier.height(14.dp))

        RoleCard(
            symbol = "▣",
            label = "Service Provider",
            title = "I provide services",
            description = "Receive service requests, find available jobs and submit proposals.",
            bottomText = "Grow your professional trade",
            onClick = onProviderClick
        )

        Spacer(Modifier.height(26.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    softSurface,
                    RoundedCornerShape(9.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "♧",
                color = primary,
                fontSize = 19.sp
            )

            Spacer(Modifier.width(12.dp))

            Text(
                text = "You can add or switch trade profiles anytime later from account settings.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = secondaryText
            )
        }

        Spacer(Modifier.height(30.dp))

        AuthFooter(
            prefix = "Already have an account?",
            action = "Log in",
            onClick = onLoginClick
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun RoleCard(
    symbol: String,
    label: String,
    title: String,
    description: String,
    bottomText: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color.White,
                RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(43.dp)
                    .background(
                        softSurface,
                        RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = symbol,
                    fontSize = 22.sp,
                    color = primary
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = label,
                fontSize = 10.sp,
                color = secondaryText,
                modifier = Modifier
                    .background(
                        softSurface,
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )

            Spacer(Modifier.width(9.dp))

            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        border,
                        RoundedCornerShape(50)
                    )
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = text
        )

        Spacer(Modifier.height(7.dp))

        Text(
            text = description,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = secondaryText
        )

        Spacer(Modifier.height(25.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = bottomText,
                fontSize = 11.sp,
                color = secondaryText,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "→",
                fontSize = 19.sp,
                color = primary
            )
        }
    }
}
