package com.bitwarden.network.serializer

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * Reads the cipher `data` field as an encrypted string.
 *
 * Current Bitwarden servers send that blob as a string. Vaultwarden 1.34 sends the legacy
 * unencrypted-shape object in the same field and puts the encrypted values on `login`, `card`,
 * and the other typed objects. An object is not an encrypted blob, so it is treated as absent.
 */
internal object FlexibleCipherDataSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return decoder.decodeString()
        return when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonNull -> null
            is JsonPrimitive -> element.content
            else -> null
        }
    }

    override fun serialize(encoder: Encoder, value: String?) {
        val jsonEncoder = encoder as? JsonEncoder
        if (jsonEncoder == null) {
            if (value == null) encoder.encodeNull() else encoder.encodeString(value)
            return
        }
        jsonEncoder.encodeJsonElement(value?.let(::JsonPrimitive) ?: JsonNull)
    }
}
