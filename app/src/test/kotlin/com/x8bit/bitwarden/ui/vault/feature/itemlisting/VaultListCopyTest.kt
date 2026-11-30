package com.x8bit.bitwarden.ui.vault.feature.itemlisting

import com.x8bit.bitwarden.ui.vault.feature.itemlisting.model.ListingItemOverflowAction.VaultAction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class VaultListCopyTest {

    @Test
    fun `generic lists prefer the note copy`() {
        val note = VaultAction.CopyNoteClick(cipherId = "id", requiresPasswordReprompt = true)
        val password = VaultAction.CopyPasswordClick(
            cipherId = "id",
            requiresPasswordReprompt = true,
        )
        assertEquals(
            note,
            primaryListCopyAction(options = listOf(password, note), preferNote = true),
        )
    }

    @Test
    fun `logins prefer the password copy`() {
        val note = VaultAction.CopyNoteClick(cipherId = "id", requiresPasswordReprompt = false)
        val password = VaultAction.CopyPasswordClick(
            cipherId = "id",
            requiresPasswordReprompt = false,
        )
        val username = VaultAction.CopyUsernameClick(username = "me")
        val totp = VaultAction.CopyTotpClick(cipherId = "id", requiresPasswordReprompt = false)
        assertEquals(
            password,
            primaryListCopyAction(
                options = listOf(username, totp, note, password),
                preferNote = false,
            ),
        )
    }

    @Test
    fun `falls back through username, code, then note`() {
        val note = VaultAction.CopyNoteClick(cipherId = "id", requiresPasswordReprompt = false)
        val username = VaultAction.CopyUsernameClick(username = "me")
        val totp = VaultAction.CopyTotpClick(cipherId = "id", requiresPasswordReprompt = false)
        assertEquals(
            username,
            primaryListCopyAction(options = listOf(totp, note, username), preferNote = false),
        )
        assertEquals(
            totp,
            primaryListCopyAction(options = listOf(note, totp), preferNote = false),
        )
        assertEquals(
            note,
            primaryListCopyAction(options = listOf(note), preferNote = false),
        )
    }

    @Test
    fun `returns null when nothing can be copied`() {
        assertNull(primaryListCopyAction(options = emptyList(), preferNote = true))
    }
}
