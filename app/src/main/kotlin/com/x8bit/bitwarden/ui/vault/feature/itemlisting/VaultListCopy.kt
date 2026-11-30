package com.x8bit.bitwarden.ui.vault.feature.itemlisting

import androidx.compose.runtime.Composable
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.model.ListingItemOverflowAction
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.model.ListingItemOverflowAction.VaultAction

/**
 * The copy action shown as the in-card trailing icon.
 *
 * Generic passwords prefer the note so the button copies the full secret.
 * Other items prefer the password, then the username, then the TOTP code,
 * and fall back to the note.
 */
fun primaryListCopyAction(
    options: List<VaultAction>,
    preferNote: Boolean,
): VaultAction? {
    val note = options.filterIsInstance<VaultAction.CopyNoteClick>().firstOrNull()
    val password = options.filterIsInstance<VaultAction.CopyPasswordClick>().firstOrNull()
    val username = options.filterIsInstance<VaultAction.CopyUsernameClick>().firstOrNull()
    val totp = options.filterIsInstance<VaultAction.CopyTotpClick>().firstOrNull()
    return if (preferNote) {
        note ?: password ?: username ?: totp
    } else {
        password ?: username ?: totp ?: note
    }
}

/**
 * Label for [option] in a vault list. Generic passwords say 复制全文.
 */
@Composable
fun vaultListOptionText(
    option: ListingItemOverflowAction,
    noteCopyLabel: String?,
): String = if (option is VaultAction.CopyNoteClick && noteCopyLabel != null) {
    noteCopyLabel
} else {
    option.title()
}

/**
 * Content description for [option] in a vault list. Generic passwords say 复制全文.
 */
@Composable
fun vaultListOptionDescription(
    option: ListingItemOverflowAction,
    noteCopyLabel: String?,
): String = if (option is VaultAction.CopyNoteClick && noteCopyLabel != null) {
    noteCopyLabel
} else {
    option.contentDescription()
}
