package org.lenny.project.profile.presentation

/** Empty title and status use localized defaults when rendered. */
data class ProfileDocumentUi(
    val title: String = "",
    val fileName: String = "",
    val status: String = "",
    val isVerified: Boolean = false
)
