package org.lenny.project.auth.domain.validation

internal fun isValidSignUpPassword(password: String): Boolean = password.length in 12..128
