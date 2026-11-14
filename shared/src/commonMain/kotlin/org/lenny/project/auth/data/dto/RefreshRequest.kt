package org.lenny.project.auth.data.dto


import kotlinx.serialization.Serializable

@Serializable
data class RefreshRequest(
    val refreshToken: String
)