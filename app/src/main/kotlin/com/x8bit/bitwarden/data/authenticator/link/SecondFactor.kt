package com.x8bit.bitwarden.data.authenticator.link

import com.bitwarden.vault.CipherListView
import com.bitwarden.vault.CipherListViewType
import com.bitwarden.vault.CipherType
import com.bitwarden.vault.CipherView
import com.x8bit.bitwarden.data.authenticator.group.isGroupCatalog
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView
import com.x8bit.bitwarden.data.autofill.util.login

/**
 * Cipher ids that have a standalone authenticator row linked to them.
 *
 * A login also counts as second factor when its own TOTP field is set.
 * That check stays on the cipher so the list does not scan authenticator rows per item.
 * Catalog rows, deleted rows, and projected login rows are not links.
 */
fun linkedSecondFactorCipherIds(entries: List<AuthenticatorEntryView>): Set<String> =
    entries.mapNotNullTo(HashSet()) { row ->
        row.extras.loginLink()?.takeIf { row.isSecondFactorLink() }
    }

private fun AuthenticatorEntryView.isSecondFactorLink(): Boolean {
    if (deletedAt != null || undecryptable || isGroupCatalog(this)) return false
    if (projectedCipherId(id) != null) return false
    return !extras.loginLink().isNullOrBlank()
}

/**
 * True when this login has a TOTP secret or a linked authenticator row.
 */
fun CipherListView.hasSecondFactor(linkedCipherIds: Set<String> = emptySet()): Boolean {
    if (type !is CipherListViewType.Login) return false
    if (!login?.totp.isNullOrBlank()) return true
    val cipherId = id ?: return false
    return cipherId in linkedCipherIds
}

/**
 * True when this login has a TOTP secret or a linked authenticator row.
 */
fun CipherView.hasSecondFactor(linkedCipherIds: Set<String> = emptySet()): Boolean {
    if (type != CipherType.LOGIN) return false
    if (!login?.totp.isNullOrBlank()) return true
    val cipherId = id ?: return false
    return cipherId in linkedCipherIds
}
