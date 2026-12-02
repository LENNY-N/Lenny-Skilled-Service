package org.lenny.project.auth

import org.lenny.project.auth.presentation.passwordreset.ForgotPasswordUiState
import org.lenny.project.auth.presentation.signup.SignUpState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PasswordValidationTest {
    @Test
    fun signupAndResetEnforceTheSameComplexityAndLengthRules() {
        val cases = listOf(
            "" to false,
            "Aa1!" + "x".repeat(7) to false,
            "Aa1!" + "x".repeat(8) to true,
            "Aa1!" + "x".repeat(68) to true,
            "Aa1!" + "x".repeat(69) to false,
            "example1234!" to false,
            "EXAMPLE1234!" to false,
            "Exampleabcd!" to false,
            "Example12345" to false,
            "Example1234 " to false,
            "Example1234\t" to false,
            "Example1234\n" to false,
            " Example1234! " to true
        )
        for ((password, expected) in cases) {
            assertEquals(expected, SignUpState(password = password).isPasswordValid, "Signup: $password")
            assertEquals(expected, ForgotPasswordUiState(password = password).passwordValid, "Reset: $password")
        }
    }

    @Test
    fun confirmationRequiresAnExactMatchIncludingWhitespace() {
        val password = " Example1234! "
        assertFalse(SignUpState(password = password, confirmPassword = password.trim()).passwordsMatch)
        assertFalse(ForgotPasswordUiState(password = password, confirmation = password.trim()).confirmationValid)
    }
}
