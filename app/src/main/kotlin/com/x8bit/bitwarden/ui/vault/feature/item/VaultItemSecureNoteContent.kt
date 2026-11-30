package com.x8bit.bitwarden.ui.vault.feature.item

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.base.util.standardHorizontalMargin
import com.bitwarden.ui.platform.components.button.BitwardenStandardIconButton
import com.bitwarden.ui.platform.components.field.BitwardenPasswordField
import com.bitwarden.ui.platform.components.icon.model.IconData
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.platform.composition.LocalShowPasswordsByDefault
import com.x8bit.bitwarden.ui.vault.generic.rememberCopyGenericPassword
import com.x8bit.bitwarden.ui.vault.feature.item.component.itemHeader
import com.x8bit.bitwarden.ui.vault.feature.item.component.vaultItemAttachments
import com.x8bit.bitwarden.ui.vault.feature.item.component.vaultItemCustomFields
import com.x8bit.bitwarden.ui.vault.feature.item.component.vaultItemHistory
import com.x8bit.bitwarden.ui.vault.feature.item.component.vaultItemNotes
import com.x8bit.bitwarden.ui.vault.feature.item.handlers.VaultCommonItemTypeHandlers

/**
 * The top level content UI state for the [VaultItemScreen] when viewing a secure note cipher.
 */
@Composable
@Suppress("LongMethod")
fun VaultItemSecureNoteContent(
    commonState: VaultItemState.ViewState.Content.Common,
    vaultCommonItemTypeHandlers: VaultCommonItemTypeHandlers,
    secretUnlocked: Boolean = false,
    onRequestReprompt: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(value = false) }
    val showByDefault = LocalShowPasswordsByDefault.current
    var showSecret by rememberSaveable { mutableStateOf(showByDefault) }
    val copySecret = rememberCopyGenericPassword()
    val locked = commonState.requiresReprompt && !secretUnlocked
    LaunchedEffect(secretUnlocked) {
        if (secretUnlocked) showSecret = true
    }
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        item {
            Spacer(Modifier.height(height = 12.dp))
        }
        itemHeader(
            value = commonState.name,
            isFavorite = commonState.favorite,
            isArchived = commonState.archived,
            iconData = commonState.iconData,
            relatedLocations = commonState.relatedLocations,
            iconTestTag = "SecureNoteItemNameIcon",
            textFieldTestTag = "SecureNoteItemNameEntry",
            isExpanded = isExpanded,
            onExpandClick = { isExpanded = !isExpanded },
            applyIconBackground = commonState.iconData is IconData.Local,
        )

        if (commonState.genericPassword) {
            item(key = "genericPassword") {
                GenericPasswordViewField(
                    value = if (locked) "" else commonState.notes.orEmpty(),
                    visible = showSecret && !locked,
                    onVisibleChange = { visible ->
                        if (visible && locked) {
                            onRequestReprompt(VaultItemState.DialogState.GenericReprompt.REVEAL)
                        } else {
                            showSecret = visible
                        }
                    },
                    onCopy = {
                        if (locked) {
                            onRequestReprompt(VaultItemState.DialogState.GenericReprompt.COPY)
                        } else {
                            copySecret(commonState.notes.orEmpty())
                        }
                    },
                )
            }
        } else {
            vaultItemNotes(
                notes = commonState.notes,
                vaultCommonItemTypeHandlers = vaultCommonItemTypeHandlers,
                showHeader = false,
            )
        }

        vaultItemCustomFields(
            customFields = commonState.customFields,
            vaultCommonItemTypeHandlers = vaultCommonItemTypeHandlers,
        )

        vaultItemAttachments(
            isInAppUpgradeAvailable = commonState.isInAppUpgradeAvailable,
            attachments = commonState.attachments,
            vaultCommonItemTypeHandlers = vaultCommonItemTypeHandlers,
        )

        vaultItemHistory(
            commonState = commonState,
            vaultCommonItemTypeHandlers = vaultCommonItemTypeHandlers,
            loginPasswordRevisionDate = null,
        )

        item {
            Spacer(modifier = Modifier.height(88.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun GenericPasswordViewField(
    value: String,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    onCopy: () -> Unit,
) {
    Spacer(modifier = Modifier.height(height = 8.dp))
    BitwardenPasswordField(
        label = stringResource(id = BitwardenString.zh_generic_password_content),
        value = value,
        onValueChange = {},
        readOnly = true,
        singleLine = false,
        showPassword = visible,
        showPasswordChange = onVisibleChange,
        keyboardType = KeyboardType.Text,
        passwordFieldTestTag = "GenericPasswordContent",
        actions = {
            BitwardenStandardIconButton(
                vectorIconRes = BitwardenDrawable.ic_copy,
                contentDescription = stringResource(
                    id = BitwardenString.zh_generic_password_copy,
                ),
                onClick = onCopy,
                modifier = Modifier.testTag(tag = "GenericPasswordCopy"),
            )
        },
        cardStyle = CardStyle.Full,
        modifier = Modifier
            .fillMaxWidth()
            .standardHorizontalMargin()
            .padding(bottom = 8.dp),
    )
}
