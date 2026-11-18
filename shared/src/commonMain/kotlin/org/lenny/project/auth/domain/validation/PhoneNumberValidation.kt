package org.lenny.project.auth.domain.validation

/** Accept local, national, and international Ethiopian mobile numbers, including pasted formatting. */
fun normalizeEthiopianPhone(input: String): String {
    val digits = input.filter { it in '0'..'9' }
    return when {
        digits.startsWith("00251") -> digits.drop(5)
        digits.startsWith("251") -> digits.drop(3)
        digits.startsWith("0") -> digits.drop(1)
        else -> digits
    }
}

fun isValidEthiopianPhone(phone: String): Boolean = phone.matches(Regex("[79][0-9]{8}"))
