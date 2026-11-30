@file:Suppress("TooManyFunctions")

package com.x8bit.bitwarden.ui.vault.feature.vault

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.base.util.standardHorizontalMargin
import com.bitwarden.ui.platform.base.util.toListItemCardStyle
import com.bitwarden.ui.platform.components.button.BitwardenTextButton
import com.bitwarden.ui.platform.components.dialog.BitwardenTwoButtonDialog
import com.bitwarden.ui.platform.components.header.BitwardenExpandingListHeader
import com.bitwarden.ui.platform.components.icon.model.IconData
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.data.platform.repository.model.VaultSection
import com.x8bit.bitwarden.ui.platform.components.dialog.BitwardenMasterPasswordDialog
import com.x8bit.bitwarden.ui.platform.components.listitem.BitwardenGroupItem
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.model.ListingItemOverflowAction
import com.x8bit.bitwarden.ui.vault.feature.vault.handlers.VaultHandlers
import com.x8bit.bitwarden.ui.vault.generic.genericPasswordSummary
import com.x8bit.bitwarden.ui.vault.generic.genericPasswordText
import com.x8bit.bitwarden.ui.vault.generic.rememberCopyGenericPassword
import kotlinx.collections.immutable.ImmutableSet

private const val TOTP_TYPES_COUNT: Int = 1
private const val HIDDEN_TYPES_COUNT: Int = 2

/**
 * Content view for the [VaultScreen].
 */
@Composable
@Suppress("LongMethod")
fun VaultContent(
    state: VaultState.ViewState.Content,
    actionCardState: VaultState.ActionCardState?,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
    modifier: Modifier = Modifier,
) {
    // Handles the master password prompt for the row click
    var masterPasswordRepromptItem by rememberSaveable {
        mutableStateOf<VaultState.ViewState.VaultItem?>(value = null)
    }
    masterPasswordRepromptItem?.let { action ->
        BitwardenMasterPasswordDialog(
            onConfirmClick = { password ->
                masterPasswordRepromptItem = null
                vaultHandlers.masterPasswordRepromptSubmit(action, password)
            },
            onDismissRequest = { masterPasswordRepromptItem = null },
        )
    }
    // Handles the master password prompt for the overflow clicks
    var overflowMasterPasswordRepromptAction by rememberSaveable {
        mutableStateOf<ListingItemOverflowAction.VaultAction?>(value = null)
    }
    overflowMasterPasswordRepromptAction?.let { action ->
        BitwardenMasterPasswordDialog(
            onConfirmClick = { password ->
                overflowMasterPasswordRepromptAction = null
                vaultHandlers.overflowMasterPasswordRepromptSubmit(action, password)
            },
            onDismissRequest = { overflowMasterPasswordRepromptAction = null },
        )
    }

    var overflowSpeedBumpAction: ListingItemOverflowAction.VaultAction? by rememberSaveable {
        mutableStateOf(value = null)
    }
    overflowSpeedBumpAction?.let { action ->
        action
            .speedBump
            ?.let { speedBump ->
                BitwardenTwoButtonDialog(
                    twoButtonDialogData = speedBump,
                    onConfirmClick = {
                        overflowSpeedBumpAction = null
                        vaultHandlers.overflowOptionClick(action)
                    },
                    onDismissClick = { overflowSpeedBumpAction = null },
                    onDismissRequest = { overflowSpeedBumpAction = null },
                )
            }
            ?: run {
                // If we somehow get here and there is no speed bump, then we should keep on going.
                overflowSpeedBumpAction = null
                vaultHandlers.overflowOptionClick(action)
            }
    }

    val onVaultItemClick: (VaultState.ViewState.VaultItem) -> Unit = { item ->
        if (item.shouldShowMasterPasswordReprompt) {
            masterPasswordRepromptItem = item
        } else {
            vaultHandlers.vaultItemClick(item)
        }
    }
    val onVaultItemOverflowOptionClick: (
        VaultState.ViewState.VaultItem,
        ListingItemOverflowAction.VaultAction,
    ) -> Unit = { item, action ->
        if (item.shouldShowMasterPasswordReprompt && action.requiresPasswordReprompt) {
            overflowMasterPasswordRepromptAction = action
        } else if (action.speedBump != null) {
            overflowSpeedBumpAction = action
        } else {
            vaultHandlers.overflowOptionClick(action)
        }
    }
    val typeLabels = VaultTypeLabels(
        login = stringResource(id = BitwardenString.type_login),
        generic = stringResource(id = BitwardenString.zh_generic_password),
        card = stringResource(id = BitwardenString.type_card),
        identity = stringResource(id = BitwardenString.type_identity),
        note = stringResource(id = BitwardenString.type_secure_note),
        ssh = stringResource(id = BitwardenString.type_ssh_key),
        bank = stringResource(id = BitwardenString.type_bank_account),
        license = stringResource(id = BitwardenString.type_license),
        passport = stringResource(id = BitwardenString.type_passport),
    )
    LazyColumn(
        modifier = modifier,
    ) {
        actionCardState?.let {
            item(key = "action_card") {
                Spacer(modifier = Modifier.height(height = 12.dp))
                VaultActionCard(
                    actionCardState = it,
                    vaultHandlers = vaultHandlers,
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .standardHorizontalMargin(),
                )
            }
        }

        typesSection(
            state = state,
            labels = typeLabels,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
        )

        totpSection(
            state = state,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
        )

        favoritesSection(
            state = state,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
            onVaultItemClick = onVaultItemClick,
            onVaultItemOverflowOptionClick = onVaultItemOverflowOptionClick,
        )

        foldersSection(
            state = state,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
            labelRes = BitwardenString.my_folders,
        )

        noFolderSection(
            state = state,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
            onVaultItemClick = onVaultItemClick,
            onVaultItemOverflowOptionClick = onVaultItemOverflowOptionClick,
        )

        collectionsSection(
            state = state,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
            labelRes = BitwardenString.shared_folders,
        )

        hiddenItemsSection(
            state = state,
            collapsedSections = collapsedSections,
            vaultHandlers = vaultHandlers,
        )

        item(key = "bottom_padding") {
            Spacer(modifier = Modifier.height(height = 88.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

/**
 * Adds the verification codes section to the list.
 */
private fun LazyListScope.totpSection(
    state: VaultState.ViewState.Content,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
) {
    if (state.totpItemsCount <= 0) return
    expandingSectionHeader(
        section = VaultSection.TOTP,
        labelRes = BitwardenString.totp,
        supportingLabel = TOTP_TYPES_COUNT.toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.TOTP in collapsedSections) return
    item(key = "verification_codes_group") {
        BitwardenGroupItem(
            startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_clock),
            label = stringResource(id = BitwardenString.verification_codes),
            supportingLabel = state.totpItemsCount.toString(),
            onClick = vaultHandlers.verificationCodesClick,
            cardStyle = CardStyle.Full,
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag("VerificationCodesFilter")
                .standardHorizontalMargin(),
        )
    }
}

/**
 * Adds the favorite items section to the list.
 */
@Suppress("LongMethod")
private fun LazyListScope.favoritesSection(
    state: VaultState.ViewState.Content,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
    onVaultItemClick: (VaultState.ViewState.VaultItem) -> Unit,
    onVaultItemOverflowOptionClick: (
        VaultState.ViewState.VaultItem,
        ListingItemOverflowAction.VaultAction,
    ) -> Unit,
) {
    if (state.favoriteItems.isEmpty()) return
    expandingSectionHeader(
        section = VaultSection.FAVORITES,
        labelRes = BitwardenString.favorites,
        supportingLabel = state.favoriteItems.count().toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.FAVORITES in collapsedSections) return
    itemsIndexed(
        items = state.favoriteItems,
        key = { _, favorite -> "favorite_${favorite.id}" },
    ) { index, favoriteItem ->
        val secret = genericPasswordText(favoriteItem.id)
        val copySecret = rememberCopyGenericPassword()
        VaultEntryListItem(
            startIcon = if (secret != null) {
                IconData.Local(iconRes = BitwardenDrawable.ic_key)
            } else {
                favoriteItem.startIcon
            },
            startIconTestTag = if (secret != null) {
                "GenericPasswordIcon"
            } else {
                favoriteItem.startIconTestTag
            },
            trailingLabelIcons = favoriteItem.extraIconList,
            label = favoriteItem.name(),
            supportingLabel = genericPreview(
                secret = secret,
                hidden = favoriteItem.shouldShowMasterPasswordReprompt,
                fallback = favoriteItem.supportingLabel?.invoke(),
            ),
            onClick = { onVaultItemClick(favoriteItem) },
            overflowOptions = favoriteItem.overflowOptions,
            onOverflowOptionClick = { action ->
                onVaultItemOverflowOptionClick(favoriteItem, action)
            },
            cardStyle = state
                .favoriteItems
                .toListItemCardStyle(index = index, dividerPadding = 56.dp),
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag("CipherCell")
                .standardHorizontalMargin(),
        )
        if (secret != null) {
            BitwardenTextButton(
                label = stringResource(id = BitwardenString.zh_generic_password_copy),
                onClick = {
                    copyGenericPassword(
                        secret = secret,
                        requiresReprompt = favoriteItem.shouldShowMasterPasswordReprompt,
                        copyAction = favoriteItem.overflowOptions
                            .filterIsInstance<ListingItemOverflowAction.VaultAction.CopyNoteClick>()
                            .firstOrNull(),
                        copySecret = copySecret,
                        onNeedsReprompt = { action ->
                            onVaultItemOverflowOptionClick(favoriteItem, action)
                        },
                    )
                },
                modifier = Modifier.standardHorizontalMargin(),
            )
        }
    }
}

/**
 * Adds the item types section to the list. Empty types stay hidden, and the
 * section sits above the item rows so it stays reachable.
 */
@Suppress("LongMethod")
private fun LazyListScope.typesSection(
    state: VaultState.ViewState.Content,
    labels: VaultTypeLabels,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
) {
    val rows = vaultTypeRows(state, labels, vaultHandlers)
    if (rows.isEmpty()) return
    expandingSectionHeader(
        section = VaultSection.TYPES,
        labelRes = BitwardenString.types,
        supportingLabel = rows.size.toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.TYPES in collapsedSections) return
    rows.forEachIndexed { index, row ->
        item(key = row.key) {
            BitwardenGroupItem(
                startIcon = IconData.Local(iconRes = row.icon, testTag = row.iconTag),
                label = row.label,
                supportingLabel = row.count.toString(),
                onClick = row.onClick,
                cardStyle = rows.toListItemCardStyle(index = index, dividerPadding = 56.dp),
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .testTag(row.rowTag)
                    .standardHorizontalMargin(),
            )
        }
    }
}

private data class VaultTypeLabels(
    val login: String,
    val generic: String,
    val card: String,
    val identity: String,
    val note: String,
    val ssh: String,
    val bank: String,
    val license: String,
    val passport: String,
)

private data class VaultTypeRow(
    val key: String,
    val label: String,
    val count: Int,
    val icon: Int,
    val iconTag: String,
    val rowTag: String,
    val onClick: () -> Unit,
)

@Suppress("LongMethod")
private fun vaultTypeRows(
    state: VaultState.ViewState.Content,
    labels: VaultTypeLabels,
    vaultHandlers: VaultHandlers,
): List<VaultTypeRow> {
    val login = labels.login
    val generic = labels.generic
    val card = labels.card
    val identity = labels.identity
    val note = labels.note
    val ssh = labels.ssh
    val bank = labels.bank
    val license = labels.license
    val passport = labels.passport
    return buildList {
        if (state.loginItemsCount > 0) {
            add(
                VaultTypeRow(
                    key = "logins_group",
                    label = login,
                    count = state.loginItemsCount,
                    icon = BitwardenDrawable.ic_globe,
                    iconTag = "LoginCipherIcon",
                    rowTag = "LoginFilter",
                    onClick = vaultHandlers.loginGroupClick,
                ),
            )
        }
        if (state.genericPasswordItemsCount > 0) {
            add(
                VaultTypeRow(
                    key = "generic_passwords_group",
                    label = generic,
                    count = state.genericPasswordItemsCount,
                    icon = BitwardenDrawable.ic_key,
                    iconTag = "GenericPasswordCipherIcon",
                    rowTag = "GenericPasswordFilter",
                    onClick = vaultHandlers.genericPasswordGroupClick,
                ),
            )
        }
        if (state.cardItemsCount > 0 && state.showCardGroup) {
            add(
                VaultTypeRow(
                    key = "cards_group",
                    label = card,
                    count = state.cardItemsCount,
                    icon = BitwardenDrawable.ic_payment_card,
                    iconTag = "CardCipherIcon",
                    rowTag = "CardFilter",
                    onClick = vaultHandlers.cardGroupClick,
                ),
            )
        }
        if (state.identityItemsCount > 0) {
            add(
                VaultTypeRow(
                    key = "identities_group",
                    label = identity,
                    count = state.identityItemsCount,
                    icon = BitwardenDrawable.ic_id_card,
                    iconTag = "IdentityCipherIcon",
                    rowTag = "IdentityFilter",
                    onClick = vaultHandlers.identityGroupClick,
                ),
            )
        }
        if (state.secureNoteItemsCount > 0) {
            add(
                VaultTypeRow(
                    key = "notes_group",
                    label = note,
                    count = state.secureNoteItemsCount,
                    icon = BitwardenDrawable.ic_note,
                    iconTag = "SecureNoteCipherIcon",
                    rowTag = "SecureNoteFilter",
                    onClick = vaultHandlers.secureNoteGroupClick,
                ),
            )
        }
        if (state.sshKeyItemsCount > 0) {
            add(
                VaultTypeRow(
                    key = "ssh_keys_group",
                    label = ssh,
                    count = state.sshKeyItemsCount,
                    icon = BitwardenDrawable.ic_ssh_key,
                    iconTag = "SshKeyCipherIcon",
                    rowTag = "SshKeyFilter",
                    onClick = vaultHandlers.sshKeyGroupClick,
                ),
            )
        }
        if (state.bankAccountItemsCount > 0 && state.showBankAccountGroup) {
            add(
                VaultTypeRow(
                    key = "bank_accounts_group",
                    label = bank,
                    count = state.bankAccountItemsCount,
                    icon = BitwardenDrawable.ic_payment_card,
                    iconTag = "BankAccountCipherIcon",
                    rowTag = "BankAccountFilter",
                    onClick = vaultHandlers.bankAccountGroupClick,
                ),
            )
        }
        if (state.licenseItemsCount > 0 && state.showLicenseGroup) {
            add(
                VaultTypeRow(
                    key = "licenses_group",
                    label = license,
                    count = state.licenseItemsCount,
                    icon = BitwardenDrawable.ic_id_card,
                    iconTag = "LicenseCipherIcon",
                    rowTag = "LicenseFilter",
                    onClick = vaultHandlers.licenseGroupClick,
                ),
            )
        }
        if (state.passportItemsCount > 0 && state.showPassportGroup) {
            add(
                VaultTypeRow(
                    key = "passports_group",
                    label = passport,
                    count = state.passportItemsCount,
                    icon = BitwardenDrawable.ic_passport,
                    iconTag = "PassportCipherIcon",
                    rowTag = "PassportFilter",
                    onClick = vaultHandlers.passportGroupClick,
                ),
            )
        }
    }
}

/**
 * Adds the folders section to the list.
 */
private fun LazyListScope.foldersSection(
    state: VaultState.ViewState.Content,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
    @StringRes labelRes: Int,
) {
    if (state.folderItems.isEmpty()) return
    expandingSectionHeader(
        section = VaultSection.FOLDERS,
        labelRes = labelRes,
        supportingLabel = state.folderItems.count().toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.FOLDERS in collapsedSections) return
    itemsIndexed(
        items = state.folderItems,
        key = { _, folder -> "folder_${folder.id}" },
    ) { index, folder ->
        BitwardenGroupItem(
            startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_folder),
            label = folder.name(),
            supportingLabel = folder.itemCount.toString(),
            onClick = { vaultHandlers.folderClick(folder) },
            cardStyle = state
                .folderItems
                .toListItemCardStyle(index = index, dividerPadding = 56.dp),
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag("FolderFilter")
                .standardHorizontalMargin(),
        )
    }
}

/**
 * Adds the items without a folder section to the list.
 */
@Suppress("LongMethod")
private fun LazyListScope.noFolderSection(
    state: VaultState.ViewState.Content,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
    onVaultItemClick: (VaultState.ViewState.VaultItem) -> Unit,
    onVaultItemOverflowOptionClick: (
        VaultState.ViewState.VaultItem,
        ListingItemOverflowAction.VaultAction,
    ) -> Unit,
) {
    if (state.noFolderItems.isEmpty()) return
    expandingSectionHeader(
        section = VaultSection.NO_FOLDER,
        labelRes = BitwardenString.folder_none,
        supportingLabel = state.noFolderItems.count().toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.NO_FOLDER in collapsedSections) return
    itemsIndexed(
        items = state.noFolderItems,
        key = { _, noFolderItem -> "no_folder_${noFolderItem.id}" },
    ) { index, noFolderItem ->
        val secret = genericPasswordText(noFolderItem.id)
        val copySecret = rememberCopyGenericPassword()
        VaultEntryListItem(
            startIcon = if (secret != null) {
                IconData.Local(iconRes = BitwardenDrawable.ic_key)
            } else {
                noFolderItem.startIcon
            },
            startIconTestTag = if (secret != null) {
                "GenericPasswordIcon"
            } else {
                noFolderItem.startIconTestTag
            },
            trailingLabelIcons = noFolderItem.extraIconList,
            label = noFolderItem.name(),
            supportingLabel = genericPreview(
                secret = secret,
                hidden = noFolderItem.shouldShowMasterPasswordReprompt,
                fallback = noFolderItem.supportingLabel?.invoke(),
            ),
            onClick = { onVaultItemClick(noFolderItem) },
            overflowOptions = noFolderItem.overflowOptions,
            onOverflowOptionClick = { action ->
                onVaultItemOverflowOptionClick(noFolderItem, action)
            },
            cardStyle = state
                .noFolderItems
                .toListItemCardStyle(index = index, dividerPadding = 56.dp),
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag("CipherCell")
                .standardHorizontalMargin(),
        )
        if (secret != null) {
            BitwardenTextButton(
                label = stringResource(id = BitwardenString.zh_generic_password_copy),
                onClick = {
                    copyGenericPassword(
                        secret = secret,
                        requiresReprompt = noFolderItem.shouldShowMasterPasswordReprompt,
                        copyAction = noFolderItem.overflowOptions
                            .filterIsInstance<ListingItemOverflowAction.VaultAction.CopyNoteClick>()
                            .firstOrNull(),
                        copySecret = copySecret,
                        onNeedsReprompt = { action ->
                            onVaultItemOverflowOptionClick(noFolderItem, action)
                        },
                    )
                },
                modifier = Modifier.standardHorizontalMargin(),
            )
        }
    }
}

/**
 * Adds the collections section to the list.
 */
private fun LazyListScope.collectionsSection(
    state: VaultState.ViewState.Content,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
    @StringRes labelRes: Int,
) {
    if (state.collectionItems.isEmpty()) return
    expandingSectionHeader(
        section = VaultSection.COLLECTIONS,
        labelRes = labelRes,
        supportingLabel = state.collectionItems.count().toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.COLLECTIONS in collapsedSections) return
    itemsIndexed(
        items = state.collectionItems,
        key = { _, collection -> "collection_${collection.id}" },
    ) { index, collection ->
        BitwardenGroupItem(
            startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_shared_folder),
            label = collection.name,
            supportingLabel = collection.itemCount.toString(),
            onClick = { vaultHandlers.collectionClick(collection) },
            cardStyle = state
                .collectionItems
                .toListItemCardStyle(index = index, dividerPadding = 56.dp),
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag("CollectionFilter")
                .standardHorizontalMargin(),
        )
    }
}

/**
 * Adds the hidden items section to the list.
 */
private fun LazyListScope.hiddenItemsSection(
    state: VaultState.ViewState.Content,
    collapsedSections: ImmutableSet<VaultSection>,
    vaultHandlers: VaultHandlers,
) {
    expandingSectionHeader(
        section = VaultSection.HIDDEN_ITEMS,
        labelRes = BitwardenString.hidden_items,
        supportingLabel = HIDDEN_TYPES_COUNT.toString(),
        collapsedSections = collapsedSections,
        onClick = vaultHandlers.sectionHeaderClick,
    )
    if (VaultSection.HIDDEN_ITEMS in collapsedSections) return
    item(key = "archive_group") {
        BitwardenGroupItem(
            startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_archive),
            endIcon = state.archiveEndIcon?.let { IconData.Local(iconRes = it) },
            label = stringResource(id = BitwardenString.archive_noun),
            subLabel = state.archiveSubText?.invoke(),
            supportingLabel = state.archivedItemsCount?.toString().orEmpty(),
            onClick = vaultHandlers.archiveClick,
            cardStyle = CardStyle.Top(dividerPadding = 56.dp),
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag(tag = "ArchiveFilter")
                .standardHorizontalMargin(),
        )
    }

    item(key = "trash_group") {
        BitwardenGroupItem(
            startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_trash),
            label = stringResource(id = BitwardenString.trash),
            supportingLabel = state.trashItemsCount.toString(),
            onClick = vaultHandlers.trashClick,
            cardStyle = CardStyle.Bottom,
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .testTag("TrashFilter")
                .standardHorizontalMargin(),
        )
    }
}

/**
 * Adds an expandable header for the given vault [section] to the list.
 */
private fun LazyListScope.expandingSectionHeader(
    section: VaultSection,
    @StringRes labelRes: Int,
    supportingLabel: String,
    collapsedSections: ImmutableSet<VaultSection>,
    onClick: (VaultSection) -> Unit,
) {
    item(key = "${section.name.lowercase()}_header") {
        BitwardenExpandingListHeader(
            label = stringResource(id = labelRes),
            supportingLabel = supportingLabel,
            isExpanded = section !in collapsedSections,
            onClick = { onClick(section) },
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .standardHorizontalMargin(),
        )
    }
}

private fun genericPreview(
    secret: String?,
    hidden: Boolean,
    fallback: String?,
): String? = if (secret != null && hidden) {
    null
} else {
    secret?.let(::genericPasswordSummary) ?: fallback
}

private fun copyGenericPassword(
    secret: String,
    requiresReprompt: Boolean,
    copyAction: ListingItemOverflowAction.VaultAction.CopyNoteClick?,
    copySecret: (String) -> Unit,
    onNeedsReprompt: (ListingItemOverflowAction.VaultAction) -> Unit,
) {
    if (requiresReprompt && copyAction != null) {
        onNeedsReprompt(copyAction)
    } else if (!requiresReprompt) {
        copySecret(secret)
    }
}
