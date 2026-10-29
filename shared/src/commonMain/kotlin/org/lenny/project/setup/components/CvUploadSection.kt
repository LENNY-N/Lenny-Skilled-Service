package org.lenny.project.setup.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.lenny.project.setup.document.SelectedDocument
import org.lenny.project.setup.document.rememberDocumentPicker
import org.lenny.project.setup.document.toFileSize

@Composable
fun CvUploadSection(
    onFileSelected: (SelectedDocument?) -> Unit
) {
    var selectedFile by remember {
        mutableStateOf<SelectedDocument?>(null)
    }

    val picker = rememberDocumentPicker { file ->
        selectedFile = file
        onFileSelected(file)
    }

    CvUploadCard(
        fileName = selectedFile?.name,
        fileSize = selectedFile?.size?.toFileSize(),
        onUpload = picker,
        onRemove = {
            selectedFile = null
            onFileSelected(null)
        }
    )
}
