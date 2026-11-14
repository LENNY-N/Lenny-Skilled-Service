package org.lenny.project.setup.document

import androidx.compose.runtime.Composable


import androidx.compose.runtime.*
import platform.Foundation.*
import platform.UIKit.*
import platform.UniformTypeIdentifiers.*
import platform.darwin.NSObject
import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
private class DocumentPickerDelegate(
    val onSelected: (SelectedDocument) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {

    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>
    ) {
        val url = didPickDocumentsAtURLs.firstOrNull()
                as? NSURL ?: return

        val accessing = url.startAccessingSecurityScopedResource()

        try {
            val data = NSData.dataWithContentsOfURL(url) ?: return
            val bytes = ByteArray(data.length.toInt())

            bytes.usePinned { pinned ->
                data.getBytes(
                    pinned.addressOf(0),
                    data.length
                )
            }

            onSelected(
                SelectedDocument(
                    name = url.lastPathComponent ?: "Document",
                    size = bytes.size.toLong(),
                    bytes = bytes
                )
            )
        } finally {
            if (accessing) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    }
}


@Composable
actual fun rememberDocumentPicker(
    onSelected: (SelectedDocument) -> Unit
): () -> Unit {
    val currentCallback = rememberUpdatedState(onSelected)

    val delegate = remember {
        DocumentPickerDelegate {
            currentCallback.value(it)
        }
    }

    return remember(delegate) {
        {
            val docxType = UTType.typeWithIdentifier(
                "org.openxmlformats.wordprocessingml.document"
            )

            val types = listOfNotNull(
                UTTypePDF,
                docxType
            )

            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = types,
                asCopy = true
            )

            picker.delegate = delegate

            val root = UIApplication.sharedApplication
                .keyWindow
                ?.rootViewController

            root?.presentViewController(
                picker,
                animated = true,
                completion = null
            )
        }
    }
}

