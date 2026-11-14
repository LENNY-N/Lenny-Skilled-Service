package org.lenny.project.utils



import androidx.compose.runtime.Composable
import io.github.vinceglb.filekit.PlatformFile

@Composable
expect fun rememberProfileCameraLauncher(
    onPhoto: (PlatformFile) -> Unit,
    onError: (String) -> Unit
): () -> Unit
