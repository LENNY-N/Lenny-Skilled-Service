package org.lenny.project.auth.presentation.google

import androidx.compose.runtime.Composable
import org.lenny.project.auth.domain.model.LoginResult

enum class GoogleSignInError {
    NOT_CONFIGURED,
    NO_ACCOUNT,
    MISSING_TOKEN,
    SDK_FAILURE,
    NETWORK,
    ACCOUNT_NOT_FOUND,
    ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL,
    BACKEND
}

internal fun LoginResult.Failure.toGoogleSignInError(): GoogleSignInError = when (this) {
    LoginResult.Failure.NETWORK_FAILURE -> GoogleSignInError.NETWORK
    LoginResult.Failure.ACCOUNT_NOT_FOUND -> GoogleSignInError.ACCOUNT_NOT_FOUND
    LoginResult.Failure.CONTACT_ALREADY_REGISTERED ->
        GoogleSignInError.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL
    else -> GoogleSignInError.BACKEND
}

@Composable
expect fun rememberGoogleSignInLauncher(
    onIdToken: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (GoogleSignInError) -> Unit
): () -> Unit
