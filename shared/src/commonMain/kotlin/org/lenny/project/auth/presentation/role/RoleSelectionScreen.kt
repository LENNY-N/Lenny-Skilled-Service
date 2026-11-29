package org.lenny.project.auth.presentation.role

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_back_arrow
import lenny.shared.generated.resources.auth_choose_the_option_that_best_describes_you
import lenny.shared.generated.resources.auth_customer
import lenny.shared.generated.resources.auth_find_skilled_providers_or_post_a_job_and_receive_proposals
import lenny.shared.generated.resources.auth_get_quotes_verified_trades
import lenny.shared.generated.resources.auth_grow_your_professional_trade
import lenny.shared.generated.resources.auth_how_would_you_like_to_use_the_app
import lenny.shared.generated.resources.auth_i_need_a_service
import lenny.shared.generated.resources.auth_i_provide_services
import lenny.shared.generated.resources.auth_log_in
import lenny.shared.generated.resources.auth_receive_service_requests_find_available_jobs_and_submit_proposals
import lenny.shared.generated.resources.auth_service_provider
import lenny.shared.generated.resources.auth_value_icon
import lenny.shared.generated.resources.signup_have_account
import org.lenny.project.auth.AuthFooter
import org.lenny.project.theme.background


import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.arrow
import lenny.shared.generated.resources.language_change_description
import lenny.shared.generated.resources.provider_icon
import lenny.shared.generated.resources.search_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.components.AuthFooter
import org.lenny.project.language.presentation.LanguageSelectorDialog
import org.lenny.project.language.presentation.LanguageSelectorUiEvent
import org.lenny.project.language.presentation.LanguageSelectorViewModel
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.theme.secondaryText

@Composable
fun RoleSelectionScreen(
    onCustomerClick: () -> Unit,
    onProviderClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
    languageViewModel: LanguageSelectorViewModel = koinViewModel()
) {
    val languageState by languageViewModel.uiState.collectAsStateWithLifecycle()
    val languageCode = languageState.language.language.accountCode
    val languageDescription = stringResource(Res.string.language_change_description, languageCode)
    LanguageSelectorDialog(languageState, languageViewModel::onEvent)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 66.dp, height = 50.dp)
                    .semantics { contentDescription = languageDescription }
                    .clickable { languageViewModel.onEvent(LanguageSelectorUiEvent.Open) }
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = languageCode,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = primary
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = stringResource(Res.string.auth_how_would_you_like_to_use_the_app),
            fontSize = 22.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = text
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = stringResource(Res.string.auth_choose_the_option_that_best_describes_you),
            fontSize = 13.sp,
            color = secondaryText
        )

        Spacer(Modifier.height(32.dp))

        RoleCard(
            symbol = Res.drawable.search_icon,
            label = stringResource(Res.string.auth_customer),
            title = stringResource(Res.string.auth_i_need_a_service),
            description = stringResource(Res.string.auth_find_skilled_providers_or_post_a_job_and_receive_proposals),
            bottomText = stringResource(Res.string.auth_get_quotes_verified_trades),
            onClick = onCustomerClick
        )

        Spacer(Modifier.height(14.dp))

        RoleCard(
            symbol = Res.drawable.provider_icon,
            label = stringResource(Res.string.auth_service_provider),
            title = stringResource(Res.string.auth_i_provide_services),
            description = stringResource(Res.string.auth_receive_service_requests_find_available_jobs_and_submit_proposals),
            bottomText = stringResource(Res.string.auth_grow_your_professional_trade),
            onClick = onProviderClick
        )


        Spacer(Modifier.height(30.dp))

        AuthFooter(
            prefix = stringResource(Res.string.signup_have_account),
            action = stringResource(Res.string.auth_log_in),
            onClick = onLoginClick
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun RoleCard(
    symbol: DrawableResource,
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
                surface,
                RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {

            Icon(
                painter= painterResource(symbol),
                stringResource(Res.string.auth_value_icon, label),
                modifier=Modifier.size(43.dp),
                tint = Color.Unspecified
            )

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

            Icon(
                painter = painterResource(Res.drawable.arrow),
                stringResource(Res.string.auth_back_arrow),
                modifier = Modifier.size(12.dp),
                tint = secondaryText
            )
        }
    }
}
