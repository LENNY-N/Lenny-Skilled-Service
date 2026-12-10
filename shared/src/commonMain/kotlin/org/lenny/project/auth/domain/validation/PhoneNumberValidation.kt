package org.lenny.project.auth.domain.validation

const val ETHIOPIAN_PHONE_LOCAL_LENGTH = 9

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

/** Normalize Ethiopian mobile input and cap it to the 9 local digits after +251. */
fun normalizeAndCapEthiopianPhone(input: String): String =
    normalizeEthiopianPhone(input).take(ETHIOPIAN_PHONE_LOCAL_LENGTH)

fun isValidEthiopianPhone(phone: String): Boolean = phone.matches(Regex("[79][0-9]{8}"))
