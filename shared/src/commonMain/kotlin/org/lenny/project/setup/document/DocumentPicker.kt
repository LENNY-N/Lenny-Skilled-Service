package org.lenny.project.setup.components.document

import androidx.compose.runtime.Composable


data class SelectedDocument(
    val name: String,
    val size: Long,
    val bytes: ByteArray
)

@Composable
expect fun rememberDocumentPicker(
    onSelected: (SelectedDocument) -> Unit
): () -> Unit

fun Long.toFileSize(): String {
    return when {
        this >= 1024 * 1024 ->
            "${(this / (1024.0 * 1024.0)).formatSize()} MB"
        this >= 1024 ->
            "${(this / 1024.0).formatSize()} KB"
        else -> "$this B"
    }
}

private fun Double.formatSize(): String {
    val rounded = (this * 10).toInt() / 10.0
    return rounded.toString()
}
