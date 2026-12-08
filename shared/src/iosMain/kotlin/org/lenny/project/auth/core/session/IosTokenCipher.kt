@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlin.io.encoding.ExperimentalEncodingApi::class)

package org.lenny.project.auth.core.session

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCHmacAlgSHA256
import platform.CoreCrypto.kCCOptionPKCS7Padding
import platform.CoreCrypto.kCCSuccess
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecRandomDefault
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy
import platform.posix.size_tVar
import kotlin.io.encoding.Base64

class IosTokenCipher(
    private val service: String = DEFAULT_SERVICE,
    private val account: String = DEFAULT_ACCOUNT
) : TokenCipher {

    override fun encrypt(plaintext: String): String {
        val keyMaterial = getOrCreateKeyMaterial()
        val encKey = keyMaterial.copyOfRange(0, AES_KEY_SIZE)
        val macKey = keyMaterial.copyOfRange(AES_KEY_SIZE, TOTAL_KEY_SIZE)

        val iv = randomBytes(IV_SIZE)
        val plaintextBytes = plaintext.encodeToByteArray()
        val ciphertext = aes256Cbc(kCCEncrypt, encKey, iv, plaintextBytes)
            ?: error("iOS AES encryption failed")

        val ivAndCiphertext = ByteArray(iv.size + ciphertext.size).apply {
            iv.copyInto(this, destinationOffset = 0)
            ciphertext.copyInto(this, destinationOffset = iv.size)
        }
        val mac = hmacSha256(macKey, ivAndCiphertext)

        val payload = ByteArray(ivAndCiphertext.size + mac.size).apply {
            ivAndCiphertext.copyInto(this, destinationOffset = 0)
            mac.copyInto(this, destinationOffset = ivAndCiphertext.size)
        }
        return ENCRYPTED_VALUE_PREFIX + Base64.Default.encode(payload)
    }

    override fun decrypt(ciphertext: String): String? {
        if (!ciphertext.startsWith(ENCRYPTED_VALUE_PREFIX)) return null

        val payload = try {
            Base64.Default.decode(ciphertext.removePrefix(ENCRYPTED_VALUE_PREFIX))
        } catch (_: IllegalArgumentException) {
            return null
        }

        val minSize = IV_SIZE + HMAC_SIZE + 1
        if (payload.size < minSize) return null

        val keyMaterial = getExistingKeyMaterial() ?: return null
        val encKey = keyMaterial.copyOfRange(0, AES_KEY_SIZE)
        val macKey = keyMaterial.copyOfRange(AES_KEY_SIZE, TOTAL_KEY_SIZE)

        val macStart = payload.size - HMAC_SIZE
        val ivAndCiphertext = payload.copyOfRange(0, macStart)
        val expectedMac = payload.copyOfRange(macStart, payload.size)
        val actualMac = hmacSha256(macKey, ivAndCiphertext)

        if (!constantTimeEquals(expectedMac, actualMac)) return null

        val iv = ivAndCiphertext.copyOfRange(0, IV_SIZE)
        val encryptedBytes = ivAndCiphertext.copyOfRange(IV_SIZE, ivAndCiphertext.size)
        val decrypted = aes256Cbc(kCCDecrypt, encKey, iv, encryptedBytes) ?: return null
        return decrypted.decodeToString()
    }

    private fun getExistingKeyMaterial(): ByteArray? {
        ensureInstallMarker()
        return readKeychainData()
    }

    private fun getOrCreateKeyMaterial(): ByteArray {
        ensureInstallMarker()
        readKeychainData()?.let { existing ->
            if (existing.size == TOTAL_KEY_SIZE) return existing
            deleteKeychainData()
        }
        val fresh = randomBytes(TOTAL_KEY_SIZE)
        saveKeychainData(fresh)
        return fresh
    }

    private fun ensureInstallMarker() {
        val defaults = NSUserDefaults.standardUserDefaults
        if (!defaults.boolForKey(INSTALL_MARKER_KEY)) {
            deleteKeychainData()
            defaults.setBool(true, forKey = INSTALL_MARKER_KEY)
        }
    }

    private fun readKeychainData(): ByteArray? = memScoped {
        val query = CFDictionaryCreateMutable(null, 5, null, null) ?: return null
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(account)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)

            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            if (status != errSecSuccess) return null

            val data = CFBridgingRelease(result.value) as? NSData ?: return null
            return data.toByteArray()
        } finally {
            serviceRef?.let { CFRelease(it) }
            accountRef?.let { CFRelease(it) }
            CFRelease(query)
        }
    }

    private fun saveKeychainData(bytes: ByteArray) {
        deleteKeychainData()
        val nsData = bytes.toNSData()
        val query = CFDictionaryCreateMutable(null, 5, null, null) ?: return
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(account)
        val dataRef = CFBridgingRetain(nsData)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            CFDictionaryAddValue(
                query,
                kSecAttrAccessible,
                kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            )
            CFDictionaryAddValue(query, kSecValueData, dataRef)
            SecItemAdd(query, null)
        } finally {
            serviceRef?.let { CFRelease(it) }
            accountRef?.let { CFRelease(it) }
            dataRef?.let { CFRelease(it) }
            CFRelease(query)
        }
    }

    private fun deleteKeychainData() {
        val query = CFDictionaryCreateMutable(null, 3, null, null) ?: return
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(account)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            SecItemDelete(query)
        } finally {
            serviceRef?.let { CFRelease(it) }
            accountRef?.let { CFRelease(it) }
            CFRelease(query)
        }
    }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).apply {
        usePinned { pinned ->
            val status = SecRandomCopyBytes(kSecRandomDefault, size.toULong(), pinned.addressOf(0))
            if (status != errSecSuccess) error("SecRandomCopyBytes failed with status $status")
        }
    }

    private fun aes256Cbc(
        operation: UInt,
        key: ByteArray,
        iv: ByteArray,
        input: ByteArray
    ): ByteArray? = memScoped {
        val outBuffer = ByteArray(input.size + AES_BLOCK_SIZE)
        val outMoved = alloc<size_tVar>()
        val status = key.usePinned { keyPinned ->
            iv.usePinned { ivPinned ->
                input.usePinned { inPinned ->
                    outBuffer.usePinned { outPinned ->
                        CCCrypt(
                            op = operation,
                            alg = kCCAlgorithmAES,
                            options = kCCOptionPKCS7Padding,
                            key = keyPinned.addressOf(0),
                            keyLength = key.size.toULong(),
                            iv = ivPinned.addressOf(0),
                            dataIn = if (input.isEmpty()) null else inPinned.addressOf(0),
                            dataInLength = input.size.toULong(),
                            dataOut = outPinned.addressOf(0),
                            dataOutAvailable = outBuffer.size.toULong(),
                            dataOutMoved = outMoved.ptr
                        )
                    }
                }
            }
        }
        if (status != kCCSuccess) return null
        outBuffer.copyOfRange(0, outMoved.value.toInt())
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = ByteArray(HMAC_SIZE)
        key.usePinned { keyPinned ->
            data.usePinned { dataPinned ->
                mac.usePinned { macPinned ->
                    CCHmac(
                        algorithm = kCCHmacAlgSHA256,
                        key = keyPinned.addressOf(0),
                        keyLength = key.size.toULong(),
                        data = if (data.isEmpty()) null else dataPinned.addressOf(0),
                        dataLength = data.size.toULong(),
                        macOut = macPinned.addressOf(0)
                    )
                }
            }
        }
        return mac
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }

    private fun NSData.toByteArray(): ByteArray {
        val size = length.toInt()
        if (size == 0) return ByteArray(0)
        return ByteArray(size).apply {
            usePinned { pinned ->
                memcpy(pinned.addressOf(0), bytes, length)
            }
        }
    }

    private fun ByteArray.toNSData(): NSData =
        if (isEmpty()) {
            NSData()
        } else {
            usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
            }
        }

    private companion object {
        const val DEFAULT_SERVICE = "org.lenny.project.session"
        const val DEFAULT_ACCOUNT = "lenny_session_key_v1"
        const val INSTALL_MARKER_KEY = "lenny_session_keychain_initialized_v1"
        const val AES_KEY_SIZE = 32
        const val HMAC_SIZE = CC_SHA256_DIGEST_LENGTH
        const val TOTAL_KEY_SIZE = AES_KEY_SIZE + HMAC_SIZE
        const val IV_SIZE = 16
        const val AES_BLOCK_SIZE = 16
    }
}
