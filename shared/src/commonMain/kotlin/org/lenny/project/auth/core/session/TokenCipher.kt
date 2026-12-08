package org.lenny.project.auth.core.session

/**
 * Encrypts and decrypts serialized session payloads before they are persisted in DataStore.
 */
interface TokenCipher {
    fun encrypt(plaintext: String): String
    fun decrypt(ciphertext: String): String?
}

internal const val ENCRYPTED_VALUE_PREFIX = "enc:v1:"

/**
 * Pass-through cipher used only in tests that do not supply a platform cipher.
 */
object NoOpTokenCipher : TokenCipher {
    override fun encrypt(plaintext: String): String = plaintext
    override fun decrypt(ciphertext: String): String = ciphertext
}
