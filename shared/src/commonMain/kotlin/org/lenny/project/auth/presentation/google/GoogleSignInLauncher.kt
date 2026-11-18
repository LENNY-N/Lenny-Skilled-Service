package org.lenny.project.auth.presentation.google

import androidx.compose.runtime.Composable

enum class GoogleSignInError { NOT_CONFIGURED, NO_ACCOUNT, MISSING_TOKEN, SDK_FAILURE, NETWORK, BACKEND }

@Composable
expect fun rememberGoogleSignInLauncher(
    onIdToken: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (GoogleSignInError) -> Unit
): () -> Unit
