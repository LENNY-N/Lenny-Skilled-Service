package org.lenny.project.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class RequestPhoneOtpRequest(
    val phone: String
)

@Serializable
data class PhoneOtpRequestedResponse(
    val challengeId: String,
    val expiresAt: String,
    val resendAvailableAt: String
)

@Serializable
data class VerifyPhoneOtpRequest(
    val challengeId: String,
    val code: String
)

@Serializable
data class PhoneAuthVerifiedResponse(
    val expiresAt: String,
    val verificationToken: String
)

@Serializable
data class PhoneVerificationTokenRequest(
    val verificationToken: String
)

typealias PhoneRegistrationRequest = PhoneVerificationTokenRequest
