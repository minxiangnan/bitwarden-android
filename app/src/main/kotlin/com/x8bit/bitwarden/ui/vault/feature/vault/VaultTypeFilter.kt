package com.x8bit.bitwarden.ui.vault.feature.vault

import androidx.annotation.StringRes
import com.bitwarden.ui.platform.resource.BitwardenString

private const val MIN_TYPES_FOR_CHIPS: Int = 2

/**
 * A vault type chip. [ALL] is 全部. The stored value is device-local and is never uploaded.
 */
enum class VaultTypeFilter(
    val storageValue: String,
    @StringRes val labelRes: Int,
) {
    ALL(storageValue = "all", labelRes = BitwardenString.zh_authenticator_filter_all),
    LOGIN(storageValue = "login", labelRes = BitwardenString.type_login),
    GENERIC(storageValue = "generic", labelRes = BitwardenString.zh_generic_password),
    CARD(storageValue = "card", labelRes = BitwardenString.type_card),
    IDENTITY(storageValue = "identity", labelRes = BitwardenString.type_identity),
    NOTE(storageValue = "note", labelRes = BitwardenString.type_secure_note),
    SSH(storageValue = "ssh", labelRes = BitwardenString.type_ssh_key),
    BANK(storageValue = "bank", labelRes = BitwardenString.type_bank_account),
    LICENSE(storageValue = "license", labelRes = BitwardenString.type_license),
    PASSPORT(storageValue = "passport", labelRes = BitwardenString.type_passport),
    ;

    /**
     * Reads stored chip values.
     */
    companion object {
        /**
         * Reads a stored chip. Null and unknown values are 全部.
         */
        fun fromStorage(value: String?): VaultTypeFilter =
            entries.firstOrNull { it.storageValue == value } ?: ALL
    }
}

/**
 * Type chips that have items, in display order. Empty types are omitted.
 * Bank, license, and passport stay reachable when those items exist.
 */
fun VaultState.ViewState.Content.vaultTypeCounts(): List<Pair<VaultTypeFilter, Int>> = buildList {
    fun add(filter: VaultTypeFilter, count: Int, shown: Boolean = true) {
        if (shown && count > 0) add(filter to count)
    }
    add(filter = VaultTypeFilter.LOGIN, count = loginItemsCount)
    add(filter = VaultTypeFilter.GENERIC, count = genericPasswordItemsCount)
    add(filter = VaultTypeFilter.CARD, count = cardItemsCount, shown = showCardGroup)
    add(filter = VaultTypeFilter.IDENTITY, count = identityItemsCount)
    add(filter = VaultTypeFilter.NOTE, count = secureNoteItemsCount)
    add(filter = VaultTypeFilter.SSH, count = sshKeyItemsCount)
    add(filter = VaultTypeFilter.BANK, count = bankAccountItemsCount, shown = showBankAccountGroup)
    add(filter = VaultTypeFilter.LICENSE, count = licenseItemsCount, shown = showLicenseGroup)
    add(filter = VaultTypeFilter.PASSPORT, count = passportItemsCount, shown = showPassportGroup)
}

/**
 * The row is useful only when there are at least two types to switch between.
 */
fun List<Pair<VaultTypeFilter, Int>>.showsVaultTypeChips(): Boolean =
    size >= MIN_TYPES_FOR_CHIPS

/**
 * The chip that should filter the list. A single type has nothing to switch, so the row
 * stays hidden and the list shows everything.
 */
fun effectiveVaultTypeFilter(
    stored: VaultTypeFilter,
    counts: List<Pair<VaultTypeFilter, Int>>,
): VaultTypeFilter {
    if (!counts.showsVaultTypeChips()) return VaultTypeFilter.ALL
    return stored.takeIf { filter -> counts.any { it.first == filter } } ?: VaultTypeFilter.ALL
}
