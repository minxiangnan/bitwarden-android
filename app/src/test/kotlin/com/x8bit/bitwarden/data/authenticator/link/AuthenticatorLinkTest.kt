package com.x8bit.bitwarden.data.authenticator.link

import com.x8bit.bitwarden.data.authenticator.group.GROUP_CATALOG_KEY
import com.x8bit.bitwarden.data.authenticator.group.GROUP_CATALOG_VALUE
import com.x8bit.bitwarden.data.authenticator.group.GROUP_FIELD
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorAlgorithm
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AuthenticatorLinkTest {
    @Test
    fun `login totp is shown and a matching standalone row is hidden and stamped`() {
        val login = LinkedLogin("login-1", "GitHub", "ada", SECRET_A)
        val row = entry("row-1", SECRET_A, "old", "Old")
        val writes = planLinkWrites(listOf(row), listOf(login))
        assertEquals("login-1", writes.single().extras.loginLink())
        val shown = projectAuthenticatorEntries(
            rows = listOf(applyLinkWrite(row, writes.single())),
            logins = listOf(login),
        )
        assertEquals(listOf("cipher-login-1"), shown.map { it.id })
        assertEquals("ada", shown.single().name)
        assertEquals("GitHub", shown.single().issuer)
        assertEquals(SECRET_A, shown.single().secret)
    }

    @Test
    fun `otpauth account is kept and the issuer falls back to the cipher name`() {
        val uri = "otpauth://totp/GitHub:ada@ex.com?secret=$SECRET_A&issuer=GitHub"
        val parts = loginTotpParts(LinkedLogin("login-1", "Cipher", "other", uri))
        assertEquals("ada@ex.com", parts?.account)
        assertEquals("GitHub", parts?.issuer)
        assertEquals(uri, parts?.uri)
    }

    @Test
    fun `raw secret uses the username then the cipher name`() {
        val parts = loginTotpParts(LinkedLogin("login-1", "Cipher", "", SECRET_A))
        assertEquals("Cipher", parts?.account)
        assertEquals("Cipher", parts?.issuer)
        assertTrue(parts?.uri.orEmpty().startsWith("otpauth://"))
    }

    @Test
    fun `two logins with one secret are both shown and the standalone row is not stamped`() {
        val first = LinkedLogin("login-1", "One", "a", SECRET_A)
        val second = LinkedLogin("login-2", "Two", "b", SECRET_A)
        val row = entry("row-1", SECRET_A)
        assertTrue(planLinkWrites(listOf(row), listOf(first, second)).isEmpty())
        val shown = projectAuthenticatorEntries(listOf(row), listOf(first, second))
        assertEquals(listOf("cipher-login-1", "cipher-login-2"), shown.map { it.id })
    }

    @Test
    fun `a link to a login that lost its totp is removed and the row shows again`() {
        val row = entry("row-1", SECRET_A).copy(
            extras = buildJsonObject { put(LOGIN_LINK_KEY, JsonPrimitive("login-1")) },
        )
        val writes = planLinkWrites(listOf(row), emptyList())
        assertNull(writes.single().extras.loginLink())
        val shown = projectAuthenticatorEntries(
            listOf(applyLinkWrite(row, writes.single())),
            emptyList(),
        )
        assertEquals(listOf("row-1"), shown.map { it.id })
    }

    @Test
    fun `a bound row follows the login when the secret changes`() {
        val login = LinkedLogin(
            "login-1",
            "GitHub",
            "ada",
            "otpauth://totp/GitHub:ada?secret=$SECRET_B&issuer=GitHub",
        )
        val row = entry("row-1", SECRET_A, "old", "Old").copy(
            extras = buildJsonObject { put(LOGIN_LINK_KEY, JsonPrimitive("login-1")) },
        )
        val write = planLinkWrites(listOf(row), listOf(login)).single()
        assertEquals(SECRET_B, write.secret)
        assertEquals("ada", write.name)
        assertEquals("GitHub", write.issuer)
        val shown = projectAuthenticatorEntries(
            listOf(applyLinkWrite(row, write)),
            listOf(login),
        )
        assertEquals(listOf("cipher-login-1"), shown.map { it.id })
        assertEquals(SECRET_B, shown.single().secret)
    }

    @Test
    fun `a deleted row with the same secret stays stored but is not shown`() {
        val login = LinkedLogin("login-1", "GitHub", "ada", SECRET_A)
        val row = entry("row-1", SECRET_A).copy(deletedAt = "2024-01-01T00:00:00Z")
        assertTrue(planLinkWrites(listOf(row), listOf(login)).isEmpty())
        val shown = projectAuthenticatorEntries(listOf(row), listOf(login))
        assertEquals(listOf("cipher-login-1"), shown.map { it.id })
        assertNull(shown.single().deletedAt)
    }

    @Test
    fun `group notes and favorite come from the hidden row`() {
        val login = LinkedLogin("login-1", "GitHub", "ada", SECRET_A)
        val row = entry("row-1", SECRET_A).copy(
            notes = "desk",
            favorite = true,
            order = "1500",
            extras = buildJsonObject {
                put(LOGIN_LINK_KEY, JsonPrimitive("login-1"))
                put(GROUP_FIELD, JsonPrimitive("work"))
            },
        )
        val shown = projectAuthenticatorEntries(listOf(row), listOf(login)).single()
        assertEquals("desk", shown.notes)
        assertTrue(shown.favorite)
        assertEquals("1500", shown.order)
        assertEquals("work", shown.extras[GROUP_FIELD].toString().trim('"'))
    }

    @Test
    fun `the group catalog stays visible`() {
        val catalog = entry("catalog", "ZHGROUPCATALOG").copy(
            extras = buildJsonObject {
                put(GROUP_CATALOG_KEY, JsonPrimitive(GROUP_CATALOG_VALUE))
            },
        )
        val shown = projectAuthenticatorEntries(listOf(catalog), emptyList())
        assertEquals(listOf("catalog"), shown.map { it.id })
    }

    @Test
    fun `a row already bound to another login cannot be chosen`() {
        val row = entry("row-1", SECRET_B).copy(
            extras = buildJsonObject { put(LOGIN_LINK_KEY, JsonPrimitive("other")) },
        )
        val logins = listOf(LinkedLogin("other", "Other", "o", SECRET_B))
        assertFalse(canBindToLogin(row, "login-1", logins))
        assertTrue(canBindToLogin(entry("row-2", SECRET_A), "login-1", logins))
    }

    private fun entry(
        id: String,
        secret: String,
        name: String = "name",
        issuer: String = "issuer",
    ) = AuthenticatorEntryView(
        id = id,
        name = name,
        issuer = issuer,
        secret = secret,
        algorithm = AuthenticatorAlgorithm.SHA1,
        digits = 6,
        period = 30,
        notes = "",
        favorite = false,
        sortOrder = 0,
        revisionDate = "",
        creationDate = "",
        extras = JsonObject(emptyMap()),
    )
}

private const val SECRET_A: String = "JBSWY3DPEHPK3PXP"
private const val SECRET_B: String = "GEZDGNBVGY3TQOJQ"
