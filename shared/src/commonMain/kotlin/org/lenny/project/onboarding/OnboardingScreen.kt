package org.lenny.project.onboarding

import lenny.shared.generated.resources.Res


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import lenny.shared.generated.resources.arrow
import lenny.shared.generated.resources.splash1
import lenny.shared.generated.resources.splash2
import lenny.shared.generated.resources.splash3
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.splashSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text_black
import org.lenny.project.theme.text_gray

data class OnboardingPage(
    val title: String,
    val description: String,
    val image: DrawableResource,
    val spacer: Dp

)

private val onboardingPages = listOf(
    OnboardingPage(
        title = "Find the right professional",
        description = "Browse service providers and compare ratings,\nexperience, availability and pricing.",
        image = Res.drawable.splash1,
        spacer = 100.dp
    ),
    OnboardingPage(
        title = "Choose how you hire",
        description = "Select a professional directly or post a job\nand receive proposals.",
        image = Res.drawable.splash2,
        spacer = 1.dp
    ),
    OnboardingPage(
        title = "Stay informed",
        description = "Track your bookings and receive updates\nat every step.",
        image = Res.drawable.splash3,
        spacer = 100.dp
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        pageCount = { onboardingPages.size }
    )
    val scope = rememberCoroutineScope()

    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Box(
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)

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
                text = if (isLastPage) "Get Started" else "Next",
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
                        text = "Already have a profile?",
                        fontSize = 11.sp,
                        color = text_black,
                    )

                    Text(
                        text = "  Sign in",
                        fontSize = 11.sp,
                        color = primary,
                        modifier= Modifier.clickable(){

                        }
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
            modifier = Modifier
                .fillMaxWidth().fillMaxHeight(),
            contentScale = ContentScale.Fit,
        )
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {


            Spacer(Modifier.height(100.dp))
            Spacer(Modifier.height(page.spacer))

            Text(
                text = page.title,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = text_black,
                textAlign = TextAlign.Center,
                lineHeight = 29.sp
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = page.description,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = text_gray,
                textAlign = TextAlign.Center
            )
        }
    }

}
