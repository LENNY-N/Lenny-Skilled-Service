package org.lenny.project.auth.domain.validation

internal fun isValidNewPassword(password: String): Boolean =
    password.length in 12..72 &&
        password.any { it in 'A'..'Z' } &&
        password.any { it in 'a'..'z' } &&
        password.any { it in '0'..'9' } &&
        password.any { it in '!'..'/' || it in ':'..'@' || it in '['..'`' || it in '{'..'~' }
