package com.x8bit.bitwarden.data.authenticator.link

import com.bitwarden.vault.CipherListViewType
import com.x8bit.bitwarden.data.authenticator.group.GROUP_CATALOG_KEY
import com.x8bit.bitwarden.data.authenticator.group.GROUP_CATALOG_VALUE
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorAlgorithm
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView
import com.x8bit.bitwarden.data.vault.datasource.sdk.model.createMockCipherListView
import com.x8bit.bitwarden.data.vault.datasource.sdk.model.createMockLoginListView
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SecondFactorTest {

    @Test
    fun `linked ids skip deleted undecryptable catalog and projected rows`() {
        val ids = linkedSecondFactorCipherIds(
            listOf(
                entry(id = "keep", link = "login-1"),
                entry(id = "gone", link = "login-2", deletedAt = "2026-01-01T00:00:00Z"),
                entry(id = "bad", link = "login-3", undecryptable = true),
                entry(id = "cipher-login-4", link = "login-4"),
                entry(id = "blank", link = null),
                entry(
                    id = "catalog",
                    link = "login-5",
                    extras = buildJsonObject {
                        put(GROUP_CATALOG_KEY, JsonPrimitive(GROUP_CATALOG_VALUE))
                    },
                ),
            ),
        )

        assertEquals(setOf("login-1"), ids)
    }

    @Test
    fun `login with a totp secret is second factor without a link`() {
        val cipher = createMockCipherListView(
            number = 1,
            type = CipherListViewType.Login(createMockLoginListView(number = 1)),
        )

        assertTrue(cipher.hasSecondFactor())
    }

    @Test
    fun `login without totp is second factor only when linked`() {
        val cipher = createMockCipherListView(
            number = 1,
            id = "login-9",
            type = CipherListViewType.Login(
                createMockLoginListView(number = 1, totp = null),
            ),
        )

        assertFalse(cipher.hasSecondFactor())
        assertTrue(cipher.hasSecondFactor(setOf("login-9")))
    }

    private fun entry(
        id: String,
        link: String?,
        deletedAt: String? = null,
        undecryptable: Boolean = false,
        extras: JsonObject = JsonObject(emptyMap()),
    ): AuthenticatorEntryView = AuthenticatorEntryView(
        id = id,
        name = id,
        issuer = "",
        secret = "JBSWY3DPEHPK3PXP",
        algorithm = AuthenticatorAlgorithm.SHA1,
        digits = 6,
        period = 30,
        notes = "",
        favorite = false,
        sortOrder = 0,
        revisionDate = "2026-01-01T00:00:00Z",
        creationDate = "2026-01-01T00:00:00Z",
        undecryptable = undecryptable,
        deletedAt = deletedAt,
        extras = extras.withLoginLink(link),
    )
}
