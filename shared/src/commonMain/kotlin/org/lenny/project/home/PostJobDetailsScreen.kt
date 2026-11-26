package org.lenny.project.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsViewModel

@Composable
fun PostJobDetailsScreen(
    viewModel: ServiceDetailsViewModel = koinViewModel(),
    modifier: Modifier = Modifier,
    submitting: Boolean = false,
    submissionFeedback: @Composable () -> Unit = {}
) {
    ServiceDetailsScreen(
        viewModel = viewModel,
        modifier = modifier,
        submitting = submitting,
        submissionFeedback = submissionFeedback
    )
}
