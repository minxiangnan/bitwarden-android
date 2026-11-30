package com.bitwarden.network.serializer

import com.bitwarden.core.data.serializer.InstantSerializer
import com.bitwarden.network.model.CipherTypeJson
import com.bitwarden.network.model.SyncResponseJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FlexibleCipherDataSerializerTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        serializersModule = SerializersModule {
            contextual(InstantSerializer())
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun `object data from Vaultwarden is ignored and the typed login is kept`() {
        val cipher = json.decodeFromString<SyncResponseJson.Cipher>(
            """
            {
              "organizationUseTotp": false,
              "reprompt": 0,
              "edit": true,
              "revisionDate": "2026-11-30T15:37:40.000Z",
              "type": 1,
              "creationDate": "2026-11-30T15:37:40.000Z",
              "id": "cipher-id",
              "viewPassword": true,
              "favorite": false,
              "data": {"name": "legacy", "password": "legacy"},
              "login": {"username": "user-blob", "password": "password-blob"}
            }
            """.trimIndent(),
        )

        assertNull(cipher.data)
        assertEquals("user-blob", cipher.login?.username)
        assertEquals("password-blob", cipher.login?.password)
    }

    @Test
    fun `string data from Bitwarden is preserved`() {
        val cipher = json.decodeFromString<SyncResponseJson.Cipher>(
            """
            {
              "organizationUseTotp": false,
              "reprompt": 0,
              "edit": true,
              "revisionDate": "2026-11-30T15:37:40.000Z",
              "type": 1,
              "creationDate": "2026-11-30T15:37:40.000Z",
              "id": "cipher-id",
              "viewPassword": true,
              "favorite": false,
              "data": "2.encrypted-blob"
            }
            """.trimIndent(),
        )

        assertEquals("2.encrypted-blob", cipher.data)
        assertNull(cipher.login)
    }

    @Suppress("DEPRECATION")
    @Test
    fun `a Vaultwarden sync cipher decodes`() {
        val payload = checkNotNull(javaClass.classLoader)
            .getResourceAsStream("vaultwarden-cipher.json")
            ?.bufferedReader()
            ?.readText()
            ?: error("missing fixture")
        val cipher = json.decodeFromString<SyncResponseJson.Cipher>(payload)

        assertNull(cipher.data)
        assertEquals(CipherTypeJson.LOGIN, cipher.type)
        assertEquals(false, cipher.login?.username.isNullOrEmpty())
    }
}
