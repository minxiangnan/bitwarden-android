package com.x8bit.bitwarden.ui.vault.feature.vault

import com.bitwarden.ui.platform.resource.BitwardenDrawable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VaultTypeFilterTest {

    @Test
    fun `empty types stay hidden and a single type hides the row`() {
        val counts = content(login = 4).vaultTypeCounts()
        assertEquals(listOf(VaultTypeFilter.LOGIN to 4), counts)
        assertFalse(counts.showsVaultTypeChips())
        assertEquals(
            VaultTypeFilter.ALL,
            effectiveVaultTypeFilter(stored = VaultTypeFilter.LOGIN, counts = counts),
        )
    }

    @Test
    fun `two types keep the remembered chip and drop an empty one`() {
        val counts = content(login = 2, generic = 1, card = 0).vaultTypeCounts()
        assertEquals(
            listOf(VaultTypeFilter.LOGIN to 2, VaultTypeFilter.GENERIC to 1),
            counts,
        )
        assertTrue(counts.showsVaultTypeChips())
        assertEquals(
            VaultTypeFilter.GENERIC,
            effectiveVaultTypeFilter(stored = VaultTypeFilter.GENERIC, counts = counts),
        )
        assertEquals(
            VaultTypeFilter.ALL,
            effectiveVaultTypeFilter(stored = VaultTypeFilter.CARD, counts = counts),
        )
    }

    @Test
    fun `card and extra types follow their flags`() {
        val hidden = content(login = 1, card = 3)
            .copy(bankAccountItemsCount = 2)
            .vaultTypeCounts()
        assertEquals(listOf(VaultTypeFilter.LOGIN to 1), hidden)
        val shown = content(login = 1, card = 3, showCard = true)
            .copy(bankAccountItemsCount = 2, showBankAccountGroup = true)
            .vaultTypeCounts()
        assertEquals(
            listOf(
                VaultTypeFilter.LOGIN to 1,
                VaultTypeFilter.CARD to 3,
                VaultTypeFilter.BANK to 2,
            ),
            shown,
        )
    }

    private fun content(
        login: Int = 0,
        generic: Int = 0,
        card: Int = 0,
        showCard: Boolean = false,
    ): VaultState.ViewState.Content = VaultState.ViewState.Content(
        itemTypesCount = 6,
        totpItemsCount = 0,
        loginItemsCount = login,
        cardItemsCount = card,
        identityItemsCount = 0,
        secureNoteItemsCount = 0,
        sshKeyItemsCount = 0,
        bankAccountItemsCount = 0,
        licenseItemsCount = 0,
        passportItemsCount = 0,
        favoriteItems = emptyList(),
        folderItems = emptyList(),
        noFolderItems = emptyList(),
        collectionItems = emptyList(),
        trashItemsCount = 0,
        archivedItemsCount = 0,
        archiveSubText = null,
        archiveEndIcon = BitwardenDrawable.ic_locked,
        showCardGroup = showCard,
        showBankAccountGroup = false,
        showLicenseGroup = false,
        showPassportGroup = false,
        genericPasswordItemsCount = generic,
    )
}
