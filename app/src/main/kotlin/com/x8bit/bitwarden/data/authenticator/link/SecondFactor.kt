package com.x8bit.bitwarden.data.authenticator.link

import com.bitwarden.vault.CipherListView
import com.bitwarden.vault.CipherListViewType
import com.bitwarden.vault.CipherType
import com.bitwarden.vault.CipherView
import com.x8bit.bitwarden.data.authenticator.group.isGroupCatalog
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView

/**
 * Cipher ids that have a standalone authenticator row linked to them.
 *
 * A login also counts as second factor when its own TOTP field is set.
 * That check stays on the cipher so the list does not scan authenticator rows per item.
 * Catalog rows, deleted rows, and projected login rows are not links.
 */
fun linkedSecondFactorCipherIds(entries: List<AuthenticatorEntryView>): Set<String> {
    val ids = HashSet<String>()
    for (row in entries) {
        if (row.deletedAt != null || row.undecryptable || isGroupCatalog(row)) continue
        if (projectedCipherId(row.id) != null) continue
        val link = row.extras.loginLink() ?: continue
        if (link.isNotBlank()) ids.add(link)
    }
    return ids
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
