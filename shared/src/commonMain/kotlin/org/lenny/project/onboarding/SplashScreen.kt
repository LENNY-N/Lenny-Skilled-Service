package org.lenny.project.onboarding

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.onboarding_lenny_skilled_services


import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.start
import org.jetbrains.compose.resources.painterResource

@Composable
fun SplashScreen(
    modifier: Modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)

) {
    Image(
        painter = painterResource(Res.drawable.start),
        contentDescription = stringResource(Res.string.onboarding_lenny_skilled_services),
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
}
