package org.lenny.project.setup.domain.model

import io.github.vinceglb.filekit.PlatformFile

data class CustomerVerificationSubmission(
    val documentType: String,
    val document: PlatformFile
)

class CustomerVerificationException(val reason: Reason, val problem: SetupRequestException? = null) : Exception(reason.name) {
    enum class Reason { INVALID_DOCUMENT, VALIDATION, UNAVAILABLE, SERVER_FAILURE, INVALID_RESPONSE }
}
