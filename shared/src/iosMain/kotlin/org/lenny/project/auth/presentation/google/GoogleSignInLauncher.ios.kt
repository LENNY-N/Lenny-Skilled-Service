package org.lenny.project.auth.presentation.google

import androidx.compose.runtime.*
import kotlinx.coroutines.launch

// Primitive callback values keep Objective-C/Swift export small and predictable.
// Error codes: configuration, missing_token, sdk. Both null means cancellation.
object IosGoogleSignInBridge {
    var launch: (((String?, String?) -> Unit) -> Unit)? = null
}

@Composable
actual fun rememberGoogleSignInLauncher(
    onIdToken: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (GoogleSignInError) -> Unit
): () -> Unit {
    val tokenCallback by rememberUpdatedState(onIdToken)
    val cancelCallback by rememberUpdatedState(onCancelled)
    val errorCallback by rememberUpdatedState(onError)
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(true) }
    var running by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        active = true
        onDispose { active = false; cancelCallback() }
    }
    return remember { {
        if (!running) {
            val launch = IosGoogleSignInBridge.launch
            if (launch == null) errorCallback(GoogleSignInError.NOT_CONFIGURED)
            else {
                running = true
                launch { token, error ->
                    scope.launch {
                        if (active && running) {
                            running = false
                            when {
                                !token.isNullOrBlank() -> tokenCallback(token)
                                error == "configuration" -> errorCallback(GoogleSignInError.NOT_CONFIGURED)
                                error == "missing_token" -> errorCallback(GoogleSignInError.MISSING_TOKEN)
                                error != null -> errorCallback(GoogleSignInError.SDK_FAILURE)
                                else -> cancelCallback()
                            }
                        }
                    }
                }
            }
        }
    } }
}
