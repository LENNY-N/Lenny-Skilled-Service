package org.lenny.project.auth.domain.validation

internal fun isValidPasswordResetEmail(email: String): Boolean = email.length <= 320 && isValidEmail(email)

internal fun isValidResetPassword(password: String): Boolean = isValidNewPassword(password)
