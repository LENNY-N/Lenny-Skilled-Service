package org.lenny.project.home.presentation.describeissue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CategorySuggestionRepository
import org.lenny.project.home.domain.repository.CategorySuggestionResult
import org.lenny.project.home.domain.repository.MAX_SUGGESTION_DESCRIPTION_LENGTH
import org.lenny.project.home.domain.repository.MIN_SUGGESTION_DESCRIPTION_LENGTH

enum class DescribeIssueError { GENERIC, UNAVAILABLE, NO_SUGGESTION }

data class DescribeIssueUiState(
    val description: String = "",
    val isLoading: Boolean = false,
    val suggestion: HomeCategory? = null,
    val error: DescribeIssueError? = null
) {
    val hasError: Boolean get() = error != null
    val canSuggest: Boolean get() = !isLoading &&
        description.trim().length in MIN_SUGGESTION_DESCRIPTION_LENGTH..MAX_SUGGESTION_DESCRIPTION_LENGTH
}

sealed interface DescribeIssueUiEvent {
    data class DescriptionChanged(val description: String) : DescribeIssueUiEvent
    data object Suggest : DescribeIssueUiEvent
    data object ChooseManually : DescribeIssueUiEvent
    data object Cancel : DescribeIssueUiEvent
}

sealed interface DescribeIssueEffect {
    data class OpenDetails(val description: String, val category: HomeCategory?) : DescribeIssueEffect
}

class DescribeIssueViewModel(private val repository: CategorySuggestionRepository) : ViewModel() {
    private val state = MutableStateFlow(DescribeIssueUiState())
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DescribeIssueUiState())
    private val effectChannel = Channel<DescribeIssueEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    private var request: Job? = null
    private var generation = 0

    fun onEvent(event: DescribeIssueUiEvent) {
        when (event) {
            is DescribeIssueUiEvent.DescriptionChanged -> {
                cancelRequest()
                state.update { it.copy(description = event.description, error = null, suggestion = null) }
            }
            DescribeIssueUiEvent.Cancel -> cancelRequest()
            DescribeIssueUiEvent.ChooseManually -> {
                cancelRequest()
                effectChannel.trySend(DescribeIssueEffect.OpenDetails(state.value.description, null))
            }
            DescribeIssueUiEvent.Suggest -> suggest()
        }
    }

    private fun cancelRequest() {
        generation++
        request?.cancel()
        request = null
        while (effectChannel.tryReceive().isSuccess) { /* Discard obsolete navigation. */ }
        state.update { it.copy(isLoading = false) }
    }

    private fun suggest() {
        val current = state.value
        if (!current.canSuggest) return
        val input = current.description.trim()
        val currentGeneration = ++generation
        state.update { it.copy(isLoading = true, error = null, suggestion = null) }
        request = viewModelScope.launch {
            try {
                val result = repository.suggest(input)
                if (currentGeneration != generation) return@launch
                when (result) {
                    is CategorySuggestionResult.Success -> {
                        state.update { it.copy(suggestion = result.category) }
                        effectChannel.send(DescribeIssueEffect.OpenDetails(input, result.category))
                    }
                    CategorySuggestionResult.Unavailable -> state.update { it.copy(error = DescribeIssueError.UNAVAILABLE) }
                    CategorySuggestionResult.NoSuggestion -> state.update { it.copy(error = DescribeIssueError.NO_SUGGESTION) }
                    CategorySuggestionResult.Failure -> state.update { it.copy(error = DescribeIssueError.GENERIC) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (currentGeneration == generation) state.update { it.copy(error = DescribeIssueError.GENERIC) }
            } finally {
                if (currentGeneration == generation) state.update { it.copy(isLoading = false) }
            }
        }
    }
}
