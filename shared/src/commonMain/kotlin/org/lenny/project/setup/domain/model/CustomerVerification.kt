package org.lenny.project.setup.domain.model

import io.github.vinceglb.filekit.PlatformFile

data class CustomerVerificationSubmission(
    val documentType: String,
    val document: PlatformFile
)