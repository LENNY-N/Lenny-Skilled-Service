package org.lenny.project.customers.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.customers.domain.*

data class CustomerProfileUiState(
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val profile: CustomerProfile? = null,
    val photo: ByteArray? = null,
    val photoLoading: Boolean = false,
    val photoFailed: Boolean = false
)

sealed interface CustomerProfileUiEvent {
    data class Load(val target: CustomerProfileTarget) : CustomerProfileUiEvent
    data object Retry : CustomerProfileUiEvent
    data object RetryPhoto : CustomerProfileUiEvent
}

class ProviderCustomerViewModel(private val repository: ProviderCustomersRepository) : ViewModel() {
    private val state = MutableStateFlow(CustomerProfileUiState())
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerProfileUiState())
    private var target: CustomerProfileTarget? = null
    private var loadJob: Job? = null
    private var photoJob: Job? = null

    fun onEvent(event: CustomerProfileUiEvent) {
        when (event) {
            is CustomerProfileUiEvent.Load -> if (target != event.target) { target = event.target; load(event.target) }
            CustomerProfileUiEvent.Retry -> target?.let(::load)
            CustomerProfileUiEvent.RetryPhoto -> target?.takeIf {
                state.value.profile?.hasPhoto == true && !state.value.photoLoading
            }?.let(::loadPhoto)
        }
    }

    private fun load(value: CustomerProfileTarget) {
        loadJob?.cancel()
        photoJob?.cancel()
        state.value = CustomerProfileUiState()
        loadJob = viewModelScope.launch {
            try {
                val profile = repository.getProfile(value)
                currentCoroutineContext().ensureActive()
                if (target != value) return@launch
                state.value = CustomerProfileUiState(isLoading = false, profile = profile)
                if (profile.hasPhoto) loadPhoto(value)
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                if (target == value) state.value = CustomerProfileUiState(isLoading = false, failed = true)
            }
        }
    }

    private fun loadPhoto(value: CustomerProfileTarget) {
        photoJob?.cancel()
        state.update { it.copy(photoLoading = true, photoFailed = false, photo = null) }
        photoJob = viewModelScope.launch {
            try {
                val bytes = repository.getPhoto(value)
                currentCoroutineContext().ensureActive()
                if (target != value) return@launch
                state.update { it.copy(photo = bytes, photoLoading = false) }
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                if (target == value) state.update { it.copy(photoLoading = false, photoFailed = true) }
            }
        }
    }
}
