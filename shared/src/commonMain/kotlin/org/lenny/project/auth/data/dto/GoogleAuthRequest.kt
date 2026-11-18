package org.lenny.project.auth.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class GoogleAuthRequest(
    val idToken: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val phone: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val requestedRole: String? = null
)
