package org.lenny.project.auth.presentation.google

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private fun Context.activity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

@Composable
actual fun rememberGoogleSignInLauncher(
    onIdToken: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (GoogleSignInError) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokenCallback by rememberUpdatedState(onIdToken)
    val cancelCallback by rememberUpdatedState(onCancelled)
    val errorCallback by rememberUpdatedState(onError)
    var running by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { cancelCallback() } }
    return remember(context, scope) { {
        if (!running) {
            running = true
            scope.launch {
                try {
                    val activity = context.activity()
                    val clientId = context.packageManager.getApplicationInfo(
                        context.packageName, PackageManager.GET_META_DATA
                    ).metaData?.getString("org.lenny.project.GOOGLE_WEB_CLIENT_ID").orEmpty()
                    if (clientId.isBlank() || !clientId.endsWith(".apps.googleusercontent.com")) {
                        errorCallback(GoogleSignInError.NOT_CONFIGURED)
                    } else if (activity == null) {
                        errorCallback(GoogleSignInError.SDK_FAILURE)
                    } else {
                        val request = GetCredentialRequest.Builder().addCredentialOption(
                            GetSignInWithGoogleOption.Builder(clientId).build()
                        ).build()
                        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
                        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                            if (token.isBlank()) errorCallback(GoogleSignInError.MISSING_TOKEN)
                            else tokenCallback(token)
                        } else errorCallback(GoogleSignInError.SDK_FAILURE)
                    }
                } catch (_: GetCredentialCancellationException) {
                    cancelCallback()
                } catch (_: NoCredentialException) {
                    errorCallback(GoogleSignInError.NO_ACCOUNT)
                } catch (exception: CancellationException) {
                    cancelCallback()
                    throw exception
                } catch (_: Exception) {
                    errorCallback(GoogleSignInError.SDK_FAILURE)
                } finally {
                    running = false
                }
            }
        }
    } }
}
