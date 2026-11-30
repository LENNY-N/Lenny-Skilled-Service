package org.lenny.project.kyc.domain.model

import kotlinx.serialization.Serializable

/**
 * Supported identity document types mapped to stable backend codes.
 */
@Serializable
enum class KycDocumentType(val requiresBack: Boolean) {
    NATIONAL_ID(requiresBack = true),
    KEBELE_ID(requiresBack = true),
    PASSPORT(requiresBack = false),
    DRIVERS_LICENSE(requiresBack = true);

    companion object {
        fun fromCode(code: String): KycDocumentType? =
            entries.firstOrNull { it.name.equals(code.trim(), ignoreCase = true) }
    }
}

enum class KycStep {
    INTRO,
    DOCUMENT_TYPE,
    ID_FRONT,
    ID_BACK,
    SELFIE,
    REVIEW,
    STATUS
}

sealed interface FaceValidationState {
    data object Processing : FaceValidationState
    data object NoFaceDetected : FaceValidationState
    data object MultipleFacesDetected : FaceValidationState
    data object TooFar : FaceValidationState
    data object TooClose : FaceValidationState
    data object OffCenter : FaceValidationState
    data object IncorrectOrientation : FaceValidationState
    data object Valid : FaceValidationState
    data class Error(val message: String? = null) : FaceValidationState
}

/**
 * Configurable thresholds for real-time on-device facial positioning validation.
 */
data class FaceValidationThresholds(
    val minFaceWidthRatio: Float = 0.28f,
    val maxFaceWidthRatio: Float = 0.72f,
    val maxCenterOffsetX: Float = 0.16f,
    val maxCenterOffsetY: Float = 0.18f,
    val maxYawDegrees: Float = 15f,
    val maxRollDegrees: Float = 15f,
    val maxPitchDegrees: Float = 15f,
    val minEyeOpenProbability: Float = 0.25f
)

data class KycCapturedMedia(
    val filePath: String,
    val sizeBytes: Long
)

enum class KycSubmissionStatus {
    NOT_SUBMITTED,
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromBackend(status: String?, submittedAt: String? = null): KycSubmissionStatus =
            when (status?.trim()?.uppercase()) {
                "APPROVED", "VERIFIED" -> APPROVED
                "PENDING", "PENDING_REVIEW" ->
                    if (!submittedAt.isNullOrBlank()) PENDING else NOT_SUBMITTED
                "REJECTED" -> REJECTED
                else -> NOT_SUBMITTED
            }
    }
}

data class KycVerificationRecord(
    val status: KycSubmissionStatus = KycSubmissionStatus.NOT_SUBMITTED,
    val decisionReason: String? = null,
    val submittedAt: String? = null,
    val reviewedAt: String? = null,
    val evidenceCount: Int = 0
)
