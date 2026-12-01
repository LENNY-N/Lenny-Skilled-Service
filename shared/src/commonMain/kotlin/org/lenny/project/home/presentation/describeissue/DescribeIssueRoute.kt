package org.lenny.project.home.presentation.describeissue

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.DescribeIssueScreen
import org.lenny.project.home.JobPhoto
import org.lenny.project.home.domain.model.HomeCategory

@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun DescribeIssueRoute(
    description: String,
    photos: List<JobPhoto>,
    onDescriptionChange: (String) -> Unit,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (JobPhoto) -> Unit,
    onBack: () -> Unit,
    onDetails: (String, HomeCategory?) -> Unit
) {
    val model: DescribeIssueViewModel = koinViewModel()
    val state by model.uiState.collectAsStateWithLifecycle()
    val openDetails by rememberUpdatedState(onDetails)
    BackHandler {
        model.onEvent(DescribeIssueUiEvent.Cancel)
        onBack()
    }
    LaunchedEffect(model) {
        model.onEvent(DescribeIssueUiEvent.DescriptionChanged(description))
        model.effects.collect { effect ->
            when (effect) {
                is DescribeIssueEffect.OpenDetails -> openDetails(effect.description, effect.category)
            }
        }
    }
    DisposableEffect(model) {
        onDispose { model.onEvent(DescribeIssueUiEvent.Cancel) }
    }
    DescribeIssueScreen(
        description = state.description,
        onDescriptionChange = {
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged(it))
            onDescriptionChange(it)
        },
        photos = photos,
        onAddPhoto = onAddPhoto,
        onRemovePhoto = onRemovePhoto,
        onBack = {
            model.onEvent(DescribeIssueUiEvent.Cancel)
            onBack()
        },
        onSuggestService = { model.onEvent(DescribeIssueUiEvent.Suggest) },
        isLoading = state.isLoading,
        error = state.error,
        onChooseManually = { model.onEvent(DescribeIssueUiEvent.ChooseManually) }
    )
}
