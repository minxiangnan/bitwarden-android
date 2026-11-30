package com.bitwarden.network.exception

/**
 * A failed request whose server body had a sentence the user can read.
 *
 * The cause is the original HTTP failure. [message] is the validation line or
 * the server's message field, not the generic "HTTP 400" text.
 */
class ServerMessageException(
    message: String,
    cause: Throwable,
) : Exception(message, cause)
