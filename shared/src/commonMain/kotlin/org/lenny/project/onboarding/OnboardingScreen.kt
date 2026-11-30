package org.lenny.project.onboarding


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.onboarding_already_have_a_profile
import lenny.shared.generated.resources.onboarding_browse_service_providers_and_compare_ratings_nexperience_availability_and_p
import lenny.shared.generated.resources.onboarding_choose_how_you_hire
import lenny.shared.generated.resources.onboarding_find_the_right_professional
import lenny.shared.generated.resources.onboarding_get_started
import lenny.shared.generated.resources.onboarding_next
import lenny.shared.generated.resources.onboarding_select_a_professional_directly_or_post_a_job_nand_receive_proposals
import lenny.shared.generated.resources.onboarding_sign_in
import lenny.shared.generated.resources.onboarding_stay_informed
import lenny.shared.generated.resources.onboarding_track_your_bookings_and_receive_updates_nat_every_step
import lenny.shared.generated.resources.section_1__splash
import lenny.shared.generated.resources.section_2__splash
import lenny.shared.generated.resources.section_3__splash
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.splashSurface
import org.lenny.project.theme.text_black
import org.lenny.project.theme.text_gray

data class OnboardingPage(
    val title: StringResource,
    val description: StringResource,
    val image: DrawableResource,
    val spacer: Dp

)

private val onboardingPages = listOf(
    OnboardingPage(
        title = Res.string.onboarding_find_the_right_professional,
        description = Res.string.onboarding_browse_service_providers_and_compare_ratings_nexperience_availability_and_p,
        image = Res.drawable.section_1__splash,
        spacer = 25.dp
    ),
    OnboardingPage(
        title = Res.string.onboarding_choose_how_you_hire,
        description = Res.string.onboarding_select_a_professional_directly_or_post_a_job_nand_receive_proposals,
        image = Res.drawable.section_2__splash,
        spacer = 1.dp
    ),
    OnboardingPage(
        title = Res.string.onboarding_stay_informed,
        description = Res.string.onboarding_track_your_bookings_and_receive_updates_nat_every_step,
        image = Res.drawable.section_3__splash,
        spacer = 200.dp
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onSignIn: () -> Unit = onFinished,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        pageCount = { onboardingPages.size }
    )
    val scope = rememberCoroutineScope()

    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Box(
        modifier = modifier.fillMaxSize()

    ) {
        // Main pages
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            OnboardingPageContent(
                page = onboardingPages[page],
                modifier = Modifier.fillMaxSize()
            )
        }

        // Fixed bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PageIndicator(
                totalPages = onboardingPages.size,
                currentPage = pagerState.currentPage
            )

            Spacer(Modifier.height(28.dp))

            PrimaryButton(
                text = if (isLastPage) stringResource(Res.string.onboarding_get_started) else stringResource(Res.string.onboarding_next),
                onClick = {
                    if (isLastPage) {
                        onFinished()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                pagerState.currentPage + 1
                            )
                        }
                    }
                }
            )

            if (isLastPage) {
                Spacer(Modifier.height(14.dp))

                Row(modifier = Modifier) {
                    Text(
                        text = stringResource(Res.string.onboarding_already_have_a_profile),
                        fontSize = 11.sp,
                        color = text_black,
                    )

                    Text(
                        text = stringResource(Res.string.onboarding_sign_in),
                        fontSize = 11.sp,
                        color = primary,
                        modifier = Modifier.clickable(onClick = onSignIn)
                    )

                }
            }
        }
    }
}


@Composable
 fun OnboardingPageContent(
    page: OnboardingPage,
    modifier: Modifier = Modifier
) {
    Box(modifier=modifier.background(splashSurface)){
        Image(
            painter = painterResource(page.image),
            contentDescription = null,
            modifier = modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {


            Spacer(Modifier.height(70.dp))
            Spacer(Modifier.height(page.spacer))

            Text(
                text = stringResource(page.title),
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = text_black,
                textAlign = TextAlign.Center,
                lineHeight = 29.sp
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = stringResource(page.description),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = text_gray,
                textAlign = TextAlign.Center
            )
        }
    }

}
