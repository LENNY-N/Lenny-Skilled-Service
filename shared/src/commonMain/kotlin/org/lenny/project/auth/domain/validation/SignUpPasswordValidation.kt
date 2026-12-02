package org.lenny.project.auth.domain.validation

internal fun isValidSignUpPassword(password: String): Boolean = isValidNewPassword(password)
