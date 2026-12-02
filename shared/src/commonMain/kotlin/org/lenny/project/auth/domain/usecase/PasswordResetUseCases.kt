package org.lenny.project.auth.domain.usecase

import org.lenny.project.auth.domain.model.PasswordResetError
import org.lenny.project.auth.domain.model.PasswordResetResult
import org.lenny.project.auth.domain.repository.PasswordResetRepository
import org.lenny.project.auth.domain.validation.isValidPasswordResetEmail
import org.lenny.project.auth.domain.validation.isValidResetPassword

class RequestPasswordResetCode(private val repository: PasswordResetRepository) {
    suspend operator fun invoke(email: String): PasswordResetResult =
        if (isValidPasswordResetEmail(email.trim())) repository.requestCode(email.trim())
        else PasswordResetResult.Failure(PasswordResetError.INVALID_INPUT)
}

class ResetPassword(private val repository: PasswordResetRepository) {
    suspend operator fun invoke(email: String, code: String, password: String): PasswordResetResult =
        if (isValidPasswordResetEmail(email.trim()) && code.matches(Regex("[0-9]{6}")) && isValidResetPassword(password)) {
            repository.resetPassword(email.trim(), code, password)
        } else PasswordResetResult.Failure(PasswordResetError.INVALID_INPUT)
}

data class PasswordResetUseCases(
    val requestCode: RequestPasswordResetCode,
    val resetPassword: ResetPassword
)
