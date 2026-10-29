package org.lenny.project.setup.document

import androidx.compose.runtime.Composable


import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberDocumentPicker(
    onSelected: (SelectedDocument) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val currentCallback = rememberUpdatedState(onSelected)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val resolver = context.contentResolver

            var name = "Document"
            var size = 0L

            resolver.query(
                uri,
                null,
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                    )
                    val sizeIndex = cursor.getColumnIndex(
                        OpenableColumns.SIZE
                    )

                    if (nameIndex >= 0) {
                        name = cursor.getString(nameIndex) ?: name
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }

            val bytes = resolver.openInputStream(uri)
                ?.use { it.readBytes() }
                ?: return@let

            currentCallback.value(
                SelectedDocument(
                    name = name,
                    size = if (size > 0) size else bytes.size.toLong(),
                    bytes = bytes
                )
            )
        }
    }

    return remember(launcher) {
        {
            launcher.launch(
                arrayOf(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
            )
        }
    }
}
