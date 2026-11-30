package com.bitwarden.network.util

import com.bitwarden.network.exception.ServerMessageException
import com.bitwarden.network.model.BitwardenError
import com.bitwarden.network.model.toBitwardenError
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private const val MAX_SERVER_MESSAGE_LENGTH: Int = 300

/**
 * Reads a user-facing sentence from an HTTP error body.
 *
 * Official clients send `message` and `validationErrors`. Vaultwarden also sends
 * `Message`, `ValidationErrors`, `error_description`, and a nested `ErrorModel`.
 * The first validation line wins. HTML and empty bodies return null.
 */
fun Throwable.serverErrorText(): String? = toBitwardenError().serverDisplayMessage()

/**
 * Keeps [serverDisplayMessage] on a [ServerMessageException] after a typed parse
 * has already read this error's body.
 */
internal fun BitwardenError.failureKeepingMessage(cause: Throwable): Throwable {
    val text = serverDisplayMessage()
    return if (text.isNullOrBlank()) cause else ServerMessageException(text, cause)
}

/**
 * Same as [serverErrorText], using this instance's already-read body.
 */
internal fun BitwardenError.serverDisplayMessage(): String? {
    val http = this as? BitwardenError.Http ?: return null
    val body = http.responseBodyString?.trim().orEmpty()
    if (body.isEmpty()) return null
    val parsed = runCatching { Json.parseToJsonElement(body) }.getOrNull()
    if (parsed is JsonObject) return parsed.serverText()
    if (body.startsWith("<") || body.length > MAX_SERVER_MESSAGE_LENGTH) return null
    return body
}

private fun JsonObject.serverText(): String? {
    val validation = entryIgnoreCase("validationErrors")
    if (validation is JsonObject) {
        validation.values.firstNotNullOfOrNull { it.firstText() }?.let { return it }
    }
    for (name in listOf("message", "error_description")) {
        val value = entryIgnoreCase(name)
        if (value is JsonPrimitive && value.isString && value.content.isNotBlank()) {
            return value.content.take(MAX_SERVER_MESSAGE_LENGTH)
        }
    }
    val nested = entryIgnoreCase("ErrorModel") ?: entryIgnoreCase("error")
    if (nested is JsonObject) return nested.serverText()
    return (nested as? JsonPrimitive)?.readableError()
}

private fun JsonObject.entryIgnoreCase(name: String): JsonElement? =
    entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

private fun JsonPrimitive.readableError(): String? {
    if (!isString) return null
    val text = content.trim()
    if (text.isEmpty() || text.equals(other = "error", ignoreCase = true)) return null
    return text.take(MAX_SERVER_MESSAGE_LENGTH)
}

private fun JsonElement.firstText(): String? = when (this) {
    is JsonArray -> firstOrNull()?.firstText()
    is JsonPrimitive -> contentOrNull?.takeIf { isString && it.isNotBlank() }
    else -> null
}
