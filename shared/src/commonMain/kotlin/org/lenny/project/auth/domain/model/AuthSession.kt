package org.lenny.project.auth.domain.model

import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class AuthSession(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
) {

    /**
     * Returns true when the access token is still usable. A 30-second buffer
     * is applied so that a token expiring within the next 30 seconds is treated
     * as already expired, avoiding 401s mid-flight.
     */
    fun isAccessTokenValid(): Boolean =
        parseInstantOrNull(accessTokenExpiresAt)
            ?.let { Clock.System.now() < it - 30.seconds }
            ?: false

    /**
     * Returns true when the refresh token has not yet expired. Same 30-second
     * buffer is applied.
     */
    fun isRefreshTokenValid(): Boolean =
        parseInstantOrNull(refreshTokenExpiresAt)
            ?.let { Clock.System.now() < it - 30.seconds }
            ?: false

    private fun parseInstantOrNull(value: String): Instant? =
        try {
            Instant.parse(value)
        } catch (_: IllegalArgumentException) {
            null
        }
}
