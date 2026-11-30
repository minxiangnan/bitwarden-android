package com.x8bit.bitwarden.ui.platform.feature.search

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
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
import com.bitwarden.ui.platform.components.dialog.BitwardenSelectionDialog
import com.bitwarden.ui.platform.components.dialog.BitwardenTwoButtonDialog
import com.bitwarden.ui.platform.components.dialog.row.BitwardenBasicDialogRow
import com.bitwarden.ui.platform.components.icon.model.IconData
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.platform.components.dialog.BitwardenMasterPasswordDialog
import com.x8bit.bitwarden.ui.platform.components.listitem.BitwardenListItem
import com.x8bit.bitwarden.ui.platform.components.listitem.SelectionItemData
import com.x8bit.bitwarden.ui.platform.components.listitem.TrailingIconAction
import com.x8bit.bitwarden.ui.platform.feature.search.handlers.SearchHandlers
import com.x8bit.bitwarden.ui.platform.feature.search.model.AutofillSelectionOption
import com.x8bit.bitwarden.ui.platform.feature.search.util.searchItemTestTag
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.model.ListingItemOverflowAction
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.primaryListCopyAction
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.vaultListOptionDescription
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.vaultListOptionText
import com.x8bit.bitwarden.ui.vault.generic.genericPasswordSummary
import com.x8bit.bitwarden.ui.vault.generic.genericPasswordText
import kotlinx.collections.immutable.toPersistentList

/**
 * The contents state for the search screen.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun SearchContent(
    viewState: SearchState.ViewState.Content,
    searchHandlers: SearchHandlers,
    searchType: SearchTypeData,
    modifier: Modifier = Modifier,
) {
    var overflowSpeedBumpAction: ListingItemOverflowAction? by rememberSaveable {
        mutableStateOf(null)
    }
    overflowSpeedBumpAction?.let { action ->
        action
            .speedBump
            ?.let { speedBump ->
                BitwardenTwoButtonDialog(
                    twoButtonDialogData = speedBump,
                    onConfirmClick = {
                        overflowSpeedBumpAction = null
                        searchHandlers.onOverflowItemClick(action)
                    },
                    onDismissClick = { overflowSpeedBumpAction = null },
                    onDismissRequest = { overflowSpeedBumpAction = null },
                )
            }
            ?: run {
                // If we somehow get here and there is no speed bump, then we should keep on going.
                overflowSpeedBumpAction = null
                searchHandlers.onOverflowItemClick(action)
            }
    }

    var autofillSelectionOptionsItem by rememberSaveable {
        mutableStateOf<SearchState.DisplayItem?>(null)
    }
    var masterPasswordRepromptData by rememberSaveable {
        mutableStateOf<MasterPasswordRepromptData?>(null)
    }
    autofillSelectionOptionsItem?.let { item ->
        AutofillSelectionDialog(
            displayItem = item,
            onAutofillItemClick = searchHandlers.onAutofillItemClick,
            onAutofillAndSaveItemClick = searchHandlers.onAutofillAndSaveItemClick,
            onViewItemClick = searchHandlers.onItemClick,
            onMasterPasswordRepromptRequest = { masterPasswordRepromptData = it },
            onDismissRequest = { autofillSelectionOptionsItem = null },
        )
    }
    masterPasswordRepromptData?.let { data ->
        BitwardenMasterPasswordDialog(
            onConfirmClick = { password ->
                searchHandlers.onMasterPasswordRepromptSubmit(password, data)
                masterPasswordRepromptData = null
            },
            onDismissRequest = {
                masterPasswordRepromptData = null
            },
        )
    }

    LazyColumn(
        modifier = modifier,
    ) {
        item {
            Spacer(modifier = Modifier.height(height = 12.dp))
        }
        itemsIndexed(viewState.displayItems) { index, it ->
            val secret = genericPasswordText(it.id)
            val noteCopyLabel = if (secret != null) {
                stringResource(id = BitwardenString.zh_generic_password_copy)
            } else {
                null
            }
            val onOption: (ListingItemOverflowAction) -> Unit = { option ->
                when (option) {
                    is ListingItemOverflowAction.SendAction -> {
                        if (option.speedBump != null) {
                            overflowSpeedBumpAction = option
                        } else {
                            searchHandlers.onOverflowItemClick(option)
                        }
                    }

                    is ListingItemOverflowAction.VaultAction -> {
                        if (option.requiresPasswordReprompt &&
                            it.shouldDisplayMasterPasswordReprompt
                        ) {
                            masterPasswordRepromptData =
                                MasterPasswordRepromptData.OverflowItem(action = option)
                        } else if (option.speedBump != null) {
                            overflowSpeedBumpAction = option
                        } else {
                            searchHandlers.onOverflowItemClick(option)
                        }
                    }
                }
            }
            val primaryCopy = primaryListCopyAction(
                options = it.overflowOptions
                    .filterIsInstance<ListingItemOverflowAction.VaultAction>(),
                preferNote = noteCopyLabel != null,
            )
            BitwardenListItem(
                startIcon = if (secret != null) {
                    IconData.Local(iconRes = BitwardenDrawable.ic_key)
                } else {
                    it.iconData
                },
                label = it.title,
                labelTestTag = it.titleTestTag,
                supportingLabel = if (
                    secret != null && it.shouldDisplayMasterPasswordReprompt
                ) {
                    null
                } else {
                    secret?.let(::genericPasswordSummary) ?: it.subtitle
                },
                supportingLabelTestTag = it.subtitleTestTag,
                optionsTestTag = it.overflowTestTag,
                onClick = {
                    if (it.autofillSelectionOptions.isNotEmpty()) {
                        autofillSelectionOptionsItem = it
                    } else if (it.shouldDisplayMasterPasswordReprompt) {
                        masterPasswordRepromptData = MasterPasswordRepromptData.ViewItem(
                            cipherId = it.id,
                            itemType = it.itemType,
                        )
                    } else {
                        searchHandlers.onItemClick(it.id, it.itemType)
                    }
                },
                trailingLabelIcons = it.extraIconList,
                selectionDataList = it
                    .overflowOptions
                    .map { option ->
                        SelectionItemData(
                            text = vaultListOptionText(
                                option = option,
                                noteCopyLabel = noteCopyLabel,
                            ),
                            contentDescription = vaultListOptionDescription(
                                option = option,
                                noteCopyLabel = noteCopyLabel,
                            ),
                            onClick = { onOption(option) },
                        )
                    }
                    .toPersistentList(),
                trailingAction = primaryCopy?.let { action ->
                    TrailingIconAction(
                        iconRes = BitwardenDrawable.ic_copy,
                        contentDescription = vaultListOptionDescription(
                            option = action,
                            noteCopyLabel = noteCopyLabel,
                        ),
                        testTag = "VaultItemCopy",
                        onClick = { onOption(action) },
                    )
                },
                cardStyle = viewState.displayItems.toListItemCardStyle(
                    index = index,
                    dividerPadding = 56.dp,
                ),
                modifier = Modifier
                    .testTag(searchType.searchItemTestTag)
                    .fillMaxWidth()
                    .standardHorizontalMargin(),
            )
        }

        item {
            Spacer(modifier = Modifier.height(height = 16.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun AutofillSelectionDialog(
    displayItem: SearchState.DisplayItem,
    onAutofillItemClick: (cipherId: String) -> Unit,
    onAutofillAndSaveItemClick: (cipherId: String) -> Unit,
    onViewItemClick: (id: String, type: SearchState.DisplayItem.ItemType) -> Unit,
    onMasterPasswordRepromptRequest: (MasterPasswordRepromptData) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val selectionCallback: (SearchState.DisplayItem, MasterPasswordRepromptData) -> Unit =
        { item, data ->
            onDismissRequest()
            if (item.shouldDisplayMasterPasswordReprompt) {
                onMasterPasswordRepromptRequest(data)
            } else {
                when (data) {
                    is MasterPasswordRepromptData.Autofill -> {
                        onAutofillItemClick(data.cipherId)
                    }

                    is MasterPasswordRepromptData.AutofillAndSave -> {
                        onAutofillAndSaveItemClick(data.cipherId)
                    }

                    is MasterPasswordRepromptData.OverflowItem -> Unit
                    is MasterPasswordRepromptData.ViewItem -> {
                        onViewItemClick(data.cipherId, data.itemType)
                    }
                }
            }
        }
    BitwardenSelectionDialog(
        title = stringResource(id = BitwardenString.autofill_or_view),
        onDismissRequest = onDismissRequest,
        selectionItems = {
            if (AutofillSelectionOption.AUTOFILL in displayItem.autofillSelectionOptions) {
                BitwardenBasicDialogRow(
                    text = stringResource(id = BitwardenString.autofill_verb),
                    onClick = {
                        selectionCallback(
                            displayItem,
                            MasterPasswordRepromptData.Autofill(cipherId = displayItem.id),
                        )
                    },
                )
            }
            if (AutofillSelectionOption.AUTOFILL_AND_SAVE in displayItem.autofillSelectionOptions) {
                BitwardenBasicDialogRow(
                    text = stringResource(id = BitwardenString.autofill_and_save),
                    onClick = {
                        selectionCallback(
                            displayItem,
                            MasterPasswordRepromptData.AutofillAndSave(cipherId = displayItem.id),
                        )
                    },
                )
            }
            if (AutofillSelectionOption.VIEW in displayItem.autofillSelectionOptions) {
                BitwardenBasicDialogRow(
                    text = stringResource(id = BitwardenString.view),
                    onClick = {
                        selectionCallback(
                            displayItem,
                            MasterPasswordRepromptData.ViewItem(
                                cipherId = displayItem.id,
                                itemType = displayItem.itemType,
                            ),
                        )
                    },
                )
            }
        },
    )
}
