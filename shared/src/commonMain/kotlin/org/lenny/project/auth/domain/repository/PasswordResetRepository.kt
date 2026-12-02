package org.lenny.project.auth.domain.repository

import org.lenny.project.auth.domain.model.PasswordResetResult

interface PasswordResetRepository {
    suspend fun requestCode(email: String): PasswordResetResult
    suspend fun resetPassword(email: String, code: String, newPassword: String): PasswordResetResult
}
