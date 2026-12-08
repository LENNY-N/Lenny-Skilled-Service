package org.lenny.project.auth

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.PasswordResetRepository
import org.lenny.project.auth.domain.usecase.*
import org.lenny.project.auth.presentation.passwordreset.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {
    @Test fun validatesInputsBlocksDuplicateRequestsAndClearsSecretsAfterSuccess() = runTest {
        withModel { model, repository, effects ->
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            runCurrent()
            assertTrue(model.uiState.value.showValidationErrors)
            assertEquals(0, repository.requests)
            model.onEvent(ForgotPasswordUiEvent.EmailChanged(" person@example.com "))
            repository.pendingCode = CompletableDeferred()
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            runCurrent()
            assertTrue(model.uiState.value.isLoading)
            assertEquals(1, repository.requests)
            repository.pendingCode!!.complete(PasswordResetResult.Success)
            runCurrent()
            assertEquals(PasswordResetStep.OTP, model.uiState.value.step)
            assertEquals("person@example.com", repository.email)
            model.onEvent(ForgotPasswordUiEvent.ResendCode)
            runCurrent()
            assertEquals(1, repository.requests)
            model.onEvent(ForgotPasswordUiEvent.ContinueWithCode)
            runCurrent()
            assertTrue(model.uiState.value.showValidationErrors)
            assertEquals(PasswordResetStep.OTP, model.uiState.value.step)
            assertEquals(0, repository.resets)
            model.onEvent(ForgotPasswordUiEvent.CodeChanged("12a34567"))
            model.onEvent(ForgotPasswordUiEvent.ContinueWithCode)
            runCurrent()
            assertEquals(PasswordResetStep.RESET, model.uiState.value.step)
            assertEquals(0, repository.resets)
            model.onEvent(ForgotPasswordUiEvent.PasswordChanged(" short "))
            model.onEvent(ForgotPasswordUiEvent.ConfirmationChanged(" short "))
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            runCurrent()
            assertFalse(model.uiState.value.passwordValid)
            assertEquals(0, repository.resets)
            model.onEvent(ForgotPasswordUiEvent.PasswordChanged(" Example1234! "))
            model.onEvent(ForgotPasswordUiEvent.ConfirmationChanged("different"))
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            runCurrent()
            assertFalse(model.uiState.value.confirmationValid)
            model.onEvent(ForgotPasswordUiEvent.ConfirmationChanged(" Example1234! "))
            repository.pendingReset = CompletableDeferred()
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            runCurrent()
            assertEquals(1, repository.resets)
            assertEquals("123456", repository.code)
            assertEquals(" Example1234! ", repository.password)
            repository.pendingReset!!.complete(PasswordResetResult.Success)
            runCurrent()
            assertEquals(ForgotPasswordUiState(step = PasswordResetStep.SUCCESS), model.uiState.value)
            assertTrue(effects.isEmpty())
            model.onEvent(ForgotPasswordUiEvent.ReturnToLogin)
            model.onEvent(ForgotPasswordUiEvent.ReturnToLogin)
            runCurrent()
            assertEquals(listOf<ForgotPasswordEffect>(ForgotPasswordEffect.ReturnToLogin), effects)
        }
    }

    @Test fun networkFailurePreservesPasswordAndRejectedCodeReturnsToOtp() = runTest {
        withModel { model, repository, _ ->
            model.onEvent(ForgotPasswordUiEvent.EmailChanged("a@example.com"))
            repository.requestResult = PasswordResetResult.Failure(PasswordResetError.NETWORK)
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            runCurrent()
            assertEquals(PasswordResetStep.EMAIL, model.uiState.value.step)
            assertEquals(PasswordResetError.NETWORK, model.uiState.value.error)
            assertFalse(model.uiState.value.isLoading)
            repository.requestResult = PasswordResetResult.Success
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            runCurrent()
            model.onEvent(ForgotPasswordUiEvent.CodeChanged("123456"))
            model.onEvent(ForgotPasswordUiEvent.ContinueWithCode)
            model.onEvent(ForgotPasswordUiEvent.PasswordChanged("Example1234!"))
            model.onEvent(ForgotPasswordUiEvent.ConfirmationChanged("Example1234!"))
            repository.resetResult = PasswordResetResult.Failure(PasswordResetError.NETWORK)
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            runCurrent()
            assertEquals(PasswordResetStep.RESET, model.uiState.value.step)
            assertEquals(PasswordResetError.NETWORK, model.uiState.value.error)
            assertEquals("Example1234!", model.uiState.value.password)
            assertFalse(model.uiState.value.isLoading)
            repository.resetResult = PasswordResetResult.Failure(PasswordResetError.INVALID_CODE)
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            runCurrent()
            assertEquals(PasswordResetStep.OTP, model.uiState.value.step)
            assertEquals(PasswordResetError.INVALID_CODE, model.uiState.value.error)
            assertEquals("", model.uiState.value.code)
            assertEquals("", model.uiState.value.password)
            assertEquals("", model.uiState.value.confirmation)
            advanceTimeBy(60_000)
            runCurrent()
            assertTrue(model.uiState.value.canResend)
            model.onEvent(ForgotPasswordUiEvent.ResendCode)
            runCurrent()
            assertEquals(3, repository.requests)
            assertEquals("", model.uiState.value.code)
            assertFalse(model.uiState.value.canResend)
            model.onEvent(ForgotPasswordUiEvent.ChangeEmail)
            runCurrent()
            assertEquals(ForgotPasswordUiState(email = "a@example.com"), model.uiState.value)
        }
    }

    @Test fun backFromPasswordCancelsResetAndReturnsThroughOtpToEmail() = runTest {
        withModel { model, repository, effects ->
            model.onEvent(ForgotPasswordUiEvent.EmailChanged("a@example.com"))
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            runCurrent()
            model.onEvent(ForgotPasswordUiEvent.PasswordChanged("Example1234!"))
            runCurrent()
            assertEquals("", model.uiState.value.password)
            model.onEvent(ForgotPasswordUiEvent.CodeChanged("123456"))
            model.onEvent(ForgotPasswordUiEvent.ContinueWithCode)
            model.onEvent(ForgotPasswordUiEvent.PasswordChanged("Example1234!"))
            model.onEvent(ForgotPasswordUiEvent.ConfirmationChanged("Example1234!"))
            repository.pendingReset = CompletableDeferred()
            model.onEvent(ForgotPasswordUiEvent.ResetPassword)
            runCurrent()
            assertTrue(model.uiState.value.isLoading)
            model.onEvent(ForgotPasswordUiEvent.Back)
            runCurrent()
            repository.pendingReset!!.complete(PasswordResetResult.Success)
            runCurrent()
            assertEquals(PasswordResetStep.OTP, model.uiState.value.step)
            assertEquals("123456", model.uiState.value.code)
            assertEquals("", model.uiState.value.password)
            assertEquals("", model.uiState.value.confirmation)
            assertFalse(model.uiState.value.isLoading)
            assertTrue(effects.isEmpty())
            model.onEvent(ForgotPasswordUiEvent.Back)
            runCurrent()
            assertEquals(ForgotPasswordUiState(email = "a@example.com"), model.uiState.value)
        }
    }

    @Test fun backCancelsInFlightRequestWithoutLateNavigationOrStateChange() = runTest {
        withModel { model, repository, effects ->
            model.onEvent(ForgotPasswordUiEvent.EmailChanged("a@example.com"))
            repository.pendingCode = CompletableDeferred()
            model.onEvent(ForgotPasswordUiEvent.SendCode)
            runCurrent()
            model.onEvent(ForgotPasswordUiEvent.Back)
            runCurrent()
            repository.pendingCode!!.complete(PasswordResetResult.Success)
            runCurrent()
            assertEquals(ForgotPasswordUiState(), model.uiState.value)
            assertEquals(listOf<ForgotPasswordEffect>(ForgotPasswordEffect.ReturnToLogin), effects)
        }
    }

    @Test fun domainValidatesApiPasswordBoundariesAndPreservesPasswordWhitespace() = runTest {
        val repository = ResetRepository()
        val useCases = useCases(repository)
        assertIs<PasswordResetResult.Failure>(useCases.requestCode("invalid"))
        for (password in listOf("Aa1!" + "x".repeat(7), "Aa1!" + "x".repeat(69),
            "example1234!", "EXAMPLE1234!", "Exampleabcd!", "Example12345", "Example1234 ")) {
            assertIs<PasswordResetResult.Failure>(useCases.resetPassword("a@example.com", "123456", password))
        }
        assertEquals(0, repository.resets)
        assertIs<PasswordResetResult.Failure>(useCases.resetPassword("a@example.com", "123456", " ".repeat(8)))
        for (length in listOf(12, 72)) {
            val password = " Aa1!" + "x".repeat(length - 6) + " "
            assertEquals(PasswordResetResult.Success, useCases.resetPassword(" a@example.com ", "123456", password))
            assertEquals(password, repository.password)
        }
    }

    private suspend fun TestScope.withModel(
        block: suspend TestScope.(ForgotPasswordViewModel, ResetRepository, MutableList<ForgotPasswordEffect>) -> Unit
    ) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = ResetRepository()
        val model = ForgotPasswordViewModel(useCases(repository))
        val effects = mutableListOf<ForgotPasswordEffect>()
        val stateCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        val effectCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
        try { block(model, repository, effects) } finally {
            stateCollector.cancel()
            effectCollector.cancel()
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private fun useCases(repository: PasswordResetRepository) =
        PasswordResetUseCases(RequestPasswordResetCode(repository), ResetPassword(repository))

    private class ResetRepository : PasswordResetRepository {
        var requests = 0
        var resets = 0
        var email = ""
        var code = ""
        var password = ""
        var requestResult: PasswordResetResult = PasswordResetResult.Success
        var resetResult: PasswordResetResult = PasswordResetResult.Success
        var pendingCode: CompletableDeferred<PasswordResetResult>? = null
        var pendingReset: CompletableDeferred<PasswordResetResult>? = null
        override suspend fun requestCode(email: String): PasswordResetResult {
            requests++
            this.email = email
            return pendingCode?.await() ?: requestResult
        }
        override suspend fun resetPassword(email: String, code: String, newPassword: String): PasswordResetResult {
            resets++
            this.email = email
            this.code = code
            password = newPassword
            return pendingReset?.await() ?: resetResult
        }
    }
}
