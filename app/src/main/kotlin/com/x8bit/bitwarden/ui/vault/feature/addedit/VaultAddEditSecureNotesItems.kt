package com.x8bit.bitwarden.ui.vault.feature.addedit

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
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
import com.bitwarden.ui.platform.components.button.model.BitwardenHelpButtonData
import com.bitwarden.ui.platform.components.field.BitwardenPasswordField
import com.bitwarden.ui.platform.components.field.BitwardenTextField
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.components.toggle.BitwardenSwitch
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.platform.composition.LocalShowPasswordsByDefault
import com.x8bit.bitwarden.ui.vault.feature.addedit.handlers.VaultAddEditCommonHandlers

/**
 * The UI for adding and editing a secure notes cipher.
 */
fun LazyListScope.vaultAddEditSecureNotesItems(
    commonState: VaultAddEditState.ViewState.Content.Common,
    commonTypeHandlers: VaultAddEditCommonHandlers,
) {
    item {
        Spacer(modifier = Modifier.height(height = 8.dp))
        if (commonState.genericPassword) {
            val showReprompt = commonState.isUnlockWithPasswordEnabled
            GenericPasswordContentField(
                value = commonState.notes,
                onValueChange = commonTypeHandlers.onNotesTextChange,
                cardStyle = if (showReprompt) CardStyle.Top() else CardStyle.Full,
            )
            if (showReprompt) {
                BitwardenSwitch(
                    label = stringResource(id = BitwardenString.password_prompt),
                    isChecked = commonState.masterPasswordReprompt,
                    onCheckedChange = commonTypeHandlers.onToggleMasterPasswordReprompt,
                    helpData = BitwardenHelpButtonData(
                        onClick = commonTypeHandlers.onTooltipClick,
                        contentDescription = stringResource(
                            id = BitwardenString.master_password_re_prompt_help,
                        ),
                        isExternalLink = true,
                    ),
                    cardStyle = CardStyle.Bottom,
                    modifier = Modifier
                        .testTag(tag = "GenericPasswordRepromptToggle")
                        .fillMaxWidth()
                        .standardHorizontalMargin(),
                )
            }
        } else {
            BitwardenTextField(
                singleLine = false,
                label = stringResource(id = BitwardenString.notes),
                value = commonState.notes,
                onValueChange = commonTypeHandlers.onNotesTextChange,
                textFieldTestTag = "ItemNotesEntry",
                cardStyle = CardStyle.Full,
                modifier = Modifier
                    .fillMaxWidth()
                    .standardHorizontalMargin(),
            )
        }
    }
}

@Composable
private fun GenericPasswordContentField(
    value: String,
    onValueChange: (String) -> Unit,
    cardStyle: CardStyle,
) {
    val showByDefault = LocalShowPasswordsByDefault.current
    var visible by rememberSaveable { mutableStateOf(showByDefault) }
    BitwardenPasswordField(
        label = stringResource(id = BitwardenString.zh_generic_password_content),
        value = value,
        onValueChange = onValueChange,
        showPassword = visible,
        showPasswordChange = { visible = it },
        singleLine = false,
        keyboardType = KeyboardType.Text,
        passwordFieldTestTag = "GenericPasswordEntry",
        cardStyle = cardStyle,
        modifier = Modifier
            .fillMaxWidth()
            .standardHorizontalMargin(),
    )
}
