package org.lenny.project.setup.data.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

@Serializable(with = ProfileImageDataSerializer::class)
data class ProfileImageData(
    val bytes: ByteArray? = null,
    val url: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as ProfileImageData
        if (bytes != null) {
            if (other.bytes == null) return false
            if (!bytes.contentEquals(other.bytes)) return false
        } else if (other.bytes != null) return false
        if (url != other.url) return false
        return true
    }

    override fun hashCode(): Int {
        var result = bytes?.contentHashCode() ?: 0
        result = 31 * result + (url?.hashCode() ?: 0)
        return result
    }
}

object ProfileImageDataSerializer : KSerializer<ProfileImageData> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("ProfileImageData", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): ProfileImageData {
        val jsonDecoder = decoder as? JsonDecoder
        if (jsonDecoder != null) {
            val element = jsonDecoder.decodeJsonElement()
            return parseJsonElement(element)
        }
        val string = decoder.decodeString()
        return parseString(string)
    }

    override fun serialize(encoder: Encoder, value: ProfileImageData) {
        when {
            value.url != null -> encoder.encodeString(value.url)
            value.bytes != null -> {
                val jsonEncoder = encoder as? JsonEncoder
                if (jsonEncoder != null) {
                    jsonEncoder.encodeJsonElement(
                        JsonArray(value.bytes.map { JsonPrimitive(it.toInt() and 0xFF) })
                    )
                } else {
                    encoder.encodeString(value.bytes.decodeToString())
                }
            }
            else -> encoder.encodeNull()
        }
    }

    private fun parseJsonElement(element: JsonElement): ProfileImageData {
        return when (element) {
            is JsonNull -> ProfileImageData()
            is JsonArray -> {
                val bytes = element.mapNotNull { primitive ->
                    val intVal = (primitive as? JsonPrimitive)?.intOrNull
                        ?: (primitive as? JsonPrimitive)?.content?.trim()?.toIntOrNull()
                    intVal?.toByte()
                }.toByteArray()
                println(">>> [ProfileImageData] Deserialized JsonArray of ${bytes.size} bytes (first 5: ${bytes.take(5)})")
                ProfileImageData(bytes = bytes.takeIf { it.isNotEmpty() })
            }
            is JsonObject -> {
                val dataArray = (element["data"] as? JsonArray)
                    ?: (element["bytes"] as? JsonArray)
                    ?: (element["buffer"] as? JsonArray)
                val bytes = dataArray?.mapNotNull { primitive ->
                    val intVal = (primitive as? JsonPrimitive)?.intOrNull
                        ?: (primitive as? JsonPrimitive)?.content?.trim()?.toIntOrNull()
                    intVal?.toByte()
                }?.toByteArray()
                println(">>> [ProfileImageData] Deserialized JsonObject with ${bytes?.size} bytes")
                ProfileImageData(bytes = bytes?.takeIf { it.isNotEmpty() })
            }
            is JsonPrimitive -> {
                if (element.isString) {
                    parseString(element.content)
                } else {
                    val intVal = element.intOrNull ?: element.content.trim().toIntOrNull()
                    intVal?.let {
                        ProfileImageData(bytes = byteArrayOf(it.toByte()))
                    } ?: ProfileImageData()
                }
            }
        }
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun parseString(str: String): ProfileImageData {
        val trimmed = str.trim()
        if (trimmed.isEmpty()) return ProfileImageData()

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
        ) {
            return ProfileImageData(url = trimmed)
        }

        if (trimmed.startsWith("data:image", ignoreCase = true) && trimmed.contains("base64,")) {
            val base64Data = trimmed.substringAfter("base64,")
            return try {
                val bytes = kotlin.io.encoding.Base64.Default.decode(base64Data)
                println(">>> [ProfileImageData] Decoded Data URI Base64: ${bytes.size} bytes")
                ProfileImageData(bytes = bytes)
            } catch (_: Exception) {
                ProfileImageData(url = trimmed)
            }
        }

        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            val numbers = trimmed.removeSurrounding("[", "]")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull()?.toByte() }
                .toByteArray()
            if (numbers.isNotEmpty()) {
                println(">>> [ProfileImageData] Parsed bracketed numbers string: ${numbers.size} bytes")
                return ProfileImageData(bytes = numbers)
            }
        }

        if (trimmed.contains(",") && trimmed.all { it.isDigit() || it == ',' || it.isWhitespace() || it == '-' }) {
            val numbers = trimmed.split(",")
                .mapNotNull { it.trim().toIntOrNull()?.toByte() }
                .toByteArray()
            if (numbers.isNotEmpty()) {
                println(">>> [ProfileImageData] Parsed comma-separated numbers: ${numbers.size} bytes")
                return ProfileImageData(bytes = numbers)
            }
        }

        return try {
            val bytes = kotlin.io.encoding.Base64.Default.decode(trimmed)
            if (bytes.size > 4 && isLikelyImageBytes(bytes)) {
                println(">>> [ProfileImageData] Decoded raw Base64 image: ${bytes.size} bytes")
                ProfileImageData(bytes = bytes)
            } else {
                ProfileImageData(url = trimmed)
            }
        } catch (_: Exception) {
            ProfileImageData(url = trimmed)
        }
    }

    private fun isLikelyImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        // PNG: 89 50 4E 47
        if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) return true
        // JPEG: FF D8 FF
        if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) return true
        // GIF: GIF8
        if (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) return true
        return false
    }
}
