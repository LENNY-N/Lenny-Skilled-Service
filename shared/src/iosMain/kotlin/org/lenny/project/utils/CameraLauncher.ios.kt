package org.lenny.project.utils

import androidx.compose.runtime.Composable
import io.github.vinceglb.filekit.PlatformFile


import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher

@Composable
actual fun rememberProfileCameraLauncher(
    onPhoto: (PlatformFile) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val cameraLauncher = rememberCameraPickerLauncher(
        onError = { error ->
            onError(error.message?:"ERROR")
        }
    ) { file ->
        file?.let(onPhoto)
    }

    return { cameraLauncher.launch() }
}
