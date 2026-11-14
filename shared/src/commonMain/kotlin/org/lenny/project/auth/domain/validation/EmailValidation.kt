package org.lenny.project.auth.domain.validation

private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

internal fun isValidEmail(email: String): Boolean = emailRegex.matches(email)
