package com.dnfapps.arrmatey.arr.api.client

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.nullable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.time.Instant

internal fun formatInstantString(string: String): String {
    val trimmed = string.trim()
    val normalized =
        if (!trimmed.contains('T', ignoreCase = true) && trimmed.contains(' ')) {
            trimmed.replaceFirst(' ', 'T')
        } else {
            trimmed
        }
    if (!normalized.contains('T', ignoreCase = true)) {
        return "${normalized}T00:00:00Z"
    }
    val tIndex = normalized.indexOf('T', ignoreCase = true)
    val datePart = normalized.substring(0, tIndex)
    val timePart = normalized.substring(tIndex + 1)
    val normalizedIso = "${datePart}T$timePart"
    if (!timePart.contains('Z', ignoreCase = true) && !timePart.contains('+') && !timePart.contains('-')) {
        return "${normalizedIso}Z"
    }
    return if (normalizedIso.endsWith('z')) {
        normalizedIso.dropLast(1) + "Z"
    } else {
        normalizedIso
    }
}

object ListenarrInstantSerializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("ListenarrInstant", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Instant {
        val string = decoder.decodeString()
        val formatted = formatInstantString(string)
        return Instant.parse(formatted)
    }

    override fun serialize(
        encoder: Encoder,
        value: Instant,
    ) {
        encoder.encodeString(value.toString())
    }
}

@OptIn(ExperimentalSerializationApi::class)
object ListenarrNullableInstantSerializer : KSerializer<Instant?> {
    override val descriptor = ListenarrInstantSerializer.descriptor.nullable

    override fun deserialize(decoder: Decoder): Instant? {
        if (!decoder.decodeNotNullMark()) {
            return decoder.decodeNull()
        }
        val string = decoder.decodeString()
        if (string.isBlank()) return null

        return try {
            val formatted = formatInstantString(string)
            Instant.parse(formatted)
        } catch (_: Exception) {
            null
        }
    }

    override fun serialize(
        encoder: Encoder,
        value: Instant?,
    ) {
        if (value != null) {
            encoder.encodeString(value.toString())
        } else {
            encoder.encodeNull()
        }
    }
}
