@file:Suppress("TooManyFunctions")

package com.x8bit.bitwarden.ui.vault.feature.vault

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.account.model.AccountSummary
import com.bitwarden.ui.platform.components.icon.model.IconData
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.util.asText
import com.x8bit.bitwarden.data.platform.repository.model.VaultSection
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import com.x8bit.bitwarden.ui.vault.components.model.CreateVaultItemType
import com.x8bit.bitwarden.ui.vault.feature.addedit.VaultAddEditState
import com.x8bit.bitwarden.ui.vault.feature.addedit.handlers.VaultAddEditCommonHandlers
import com.x8bit.bitwarden.ui.vault.feature.addedit.model.CustomFieldAction
import com.x8bit.bitwarden.ui.vault.feature.addedit.model.CustomFieldType
import com.x8bit.bitwarden.ui.vault.feature.addedit.vaultAddEditSecureNotesItems
import com.x8bit.bitwarden.ui.vault.feature.item.VaultItemSecureNoteContent
import com.x8bit.bitwarden.ui.vault.feature.item.VaultItemState
import com.x8bit.bitwarden.ui.vault.feature.item.handlers.VaultCommonItemTypeHandlers
import com.x8bit.bitwarden.ui.vault.feature.itemlisting.model.ListingItemOverflowAction
import com.x8bit.bitwarden.ui.vault.feature.vault.handlers.VaultHandlers
import com.x8bit.bitwarden.ui.vault.feature.vault.model.VaultFilterType
import com.x8bit.bitwarden.ui.vault.generic.GenericPasswordMemory
import com.x8bit.bitwarden.ui.vault.model.VaultCollection
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Light and dark shots of the vault type section and the generic-password reprompt control.
 */
@Config(qualifiers = "zh-rCN-w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VaultTypeSectionCaptureTest : BitwardenComposeTest() {

    @After
    fun clearMemory() {
        GenericPasswordMemory.forget(CIPHER_ID)
    }

    @Test
    fun `captures the type chips in light`() = captureTypes(AppTheme.LIGHT, "light")

    @Test
    fun `captures the type chips in dark`() = captureTypes(AppTheme.DARK, "dark")

    @Test
    fun `captures a selected type chip in light`() = captureSelected(AppTheme.LIGHT, "light")

    @Test
    fun `captures a selected type chip in dark`() = captureSelected(AppTheme.DARK, "dark")

    @Test
    fun `captures the generic password reprompt toggle in light`() =
        captureEdit(AppTheme.LIGHT, "light")

    @Test
    fun `captures the generic password reprompt toggle in dark`() =
        captureEdit(AppTheme.DARK, "dark")

    @Test
    fun `trailing copy click sends the note action`() {
        var clicked = false
        setContent(theme = AppTheme.LIGHT) {
            VaultEntryListItem(
                startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_key),
                startIconTestTag = "icon",
                label = "家里 Wi-Fi",
                onClick = {},
                overflowOptions = persistentListOf(
                    ListingItemOverflowAction.VaultAction.CopyNoteClick(
                        cipherId = CIPHER_ID,
                        requiresPasswordReprompt = true,
                    ),
                ),
                onOverflowOptionClick = { action ->
                    clicked = action is ListingItemOverflowAction.VaultAction.CopyNoteClick &&
                        action.requiresPasswordReprompt
                },
                cardStyle = CardStyle.Full,
                noteCopyLabel = "复制全文",
            )
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.onNodeWithText("复制全文").assertDoesNotExist()
        val copyNode = composeTestRule.onNodeWithTag("VaultItemCopy").fetchSemanticsNode()
        copyNode.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
        assertTrue(clicked)
    }

    @Test
    fun `captures the in-card copy button in light`() = captureCopy(AppTheme.LIGHT, "light")

    @Test
    fun `captures the in-card copy button in dark`() = captureCopy(AppTheme.DARK, "dark")

    @Test
    fun `captures a locked generic password in light`() = captureView(AppTheme.LIGHT, "light")

    @Test
    fun `captures a locked generic password in dark`() = captureView(AppTheme.DARK, "dark")

    private fun captureTypes(theme: AppTheme, themeName: String) {
        File(CHIP_OUTPUT).mkdirs()
        GenericPasswordMemory.remember(CIPHER_ID, text = "wifi-secret")
        setContent(theme = theme) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 420.dp)
                    .testTag(tag = "vault-chips"),
            ) {
                VaultContent(
                    state = typeState(),
                    actionCardState = null,
                    collapsedSections = persistentSetOf(),
                    vaultHandlers = idleHandlers(),
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        save(directory = CHIP_OUTPUT, tag = "vault-chips", themeName = themeName)
    }

    private fun captureSelected(theme: AppTheme, themeName: String) {
        File(CHIP_OUTPUT).mkdirs()
        setContent(theme = theme) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 220.dp)
                    .testTag(tag = "vault-chips-login"),
            ) {
                VaultContent(
                    state = typeState().copy(
                        filteredItems = listOf(loginItem()),
                    ),
                    actionCardState = null,
                    collapsedSections = persistentSetOf(),
                    vaultHandlers = idleHandlers(),
                    vaultTypeFilter = VaultTypeFilter.LOGIN.storageValue,
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        save(directory = CHIP_OUTPUT, tag = "vault-chips-login", themeName = themeName)
    }

    private fun captureCopy(theme: AppTheme, themeName: String) {
        File(COPY_OUTPUT).mkdirs()
        GenericPasswordMemory.remember(CIPHER_ID, text = "wifi-secret")
        setContent(theme = theme) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 420.dp)
                    .testTag(tag = "vault-copy"),
            ) {
                VaultContent(
                    state = typeState(),
                    actionCardState = null,
                    collapsedSections = persistentSetOf(),
                    vaultHandlers = idleHandlers(),
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.onNodeWithText("复制全文").assertDoesNotExist()
        composeTestRule
            .onNodeWithContentDescription("复制全文")
            .assertIsDisplayed()
        save(directory = COPY_OUTPUT, tag = "vault-copy", themeName = themeName)
        composeTestRule.onNodeWithTag("VaultItemCopy").assertIsDisplayed()
    }

    private fun captureEdit(theme: AppTheme, themeName: String) {
        File(OUTPUT).mkdirs()
        setContent(theme = theme) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 280.dp)
                    .testTag(tag = "generic-edit"),
            ) {
                GenericEditPage()
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        save(directory = OUTPUT, tag = "generic-edit", themeName = themeName)
    }

    private fun captureView(theme: AppTheme, themeName: String) {
        File(OUTPUT).mkdirs()
        setContent(theme = theme) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 220.dp)
                    .testTag(tag = "generic-view"),
            ) {
                VaultItemSecureNoteContent(
                    commonState = lockedGenericNote(),
                    vaultCommonItemTypeHandlers = idleItemHandlers(),
                    secretUnlocked = false,
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        save(directory = OUTPUT, tag = "generic-view", themeName = themeName)
    }

    private fun save(directory: String, tag: String, themeName: String) {
        val image = composeTestRule.onNodeWithTag(tag).captureToImage()
        writePng(
            directory = directory,
            bitmap = image.asAndroidBitmap(),
            name = "$tag-$themeName.png",
        )
    }

    private fun writePng(directory: String, bitmap: Bitmap, name: String) {
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        FileOutputStream(File(directory, name)).use { stream ->
            copy.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}

@Composable
private fun GenericEditPage() {
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        vaultAddEditSecureNotesItems(
            commonState = VaultAddEditState.ViewState.Content.Common(
                name = "家里 Wi-Fi",
                notes = "wifi-secret",
                genericPassword = true,
                masterPasswordReprompt = true,
            ),
            commonTypeHandlers = idleEditHandlers(),
        )
    }
}

private fun typeState(): VaultState.ViewState.Content =
    VaultState.ViewState.Content(
        loginItemsCount = 12,
        cardItemsCount = 2,
        identityItemsCount = 1,
        secureNoteItemsCount = 4,
        favoriteItems = listOf(repromptItem()),
        folderItems = emptyList(),
        noFolderItems = emptyList(),
        collectionItems = emptyList(),
        trashItemsCount = 0,
        totpItemsCount = 0,
        itemTypesCount = 6,
        sshKeyItemsCount = 1,
        bankAccountItemsCount = 0,
        licenseItemsCount = 0,
        passportItemsCount = 0,
        archivedItemsCount = 0,
        archiveSubText = null,
        archiveEndIcon = null,
        showCardGroup = true,
        showBankAccountGroup = false,
        showLicenseGroup = false,
        showPassportGroup = false,
        genericPasswordItemsCount = 3,
    )

private fun loginItem(): VaultState.ViewState.VaultItem.Login =
    VaultState.ViewState.VaultItem.Login(
        id = "login-1",
        name = "工作邮箱".asText(),
        username = "me@example.com".asText(),
        overflowOptions = persistentListOf(),
        shouldShowMasterPasswordReprompt = false,
        hasDecryptionError = false,
    )

private fun repromptItem(): VaultState.ViewState.VaultItem.SecureNote =
    VaultState.ViewState.VaultItem.SecureNote(
        id = CIPHER_ID,
        name = "家里 Wi-Fi".asText(),
        startIcon = IconData.Local(iconRes = BitwardenDrawable.ic_key),
        overflowOptions = persistentListOf(
            ListingItemOverflowAction.VaultAction.CopyNoteClick(
                cipherId = CIPHER_ID,
                requiresPasswordReprompt = true,
            ),
        ),
        hasDecryptionError = false,
        shouldShowMasterPasswordReprompt = true,
    )

private fun lockedGenericNote(): VaultItemState.ViewState.Content.Common =
    VaultItemState.ViewState.Content.Common(
        name = "家里 Wi-Fi",
        created = "今天".asText(),
        lastUpdated = "今天".asText(),
        notes = "wifi-secret",
        customFields = persistentListOf(),
        requiresCloneConfirmation = false,
        attachments = persistentListOf(),
        canDelete = true,
        canRestore = false,
        canAssignToCollections = false,
        canEdit = true,
        favorite = false,
        archived = false,
        passwordHistoryCount = null,
        iconData = IconData.Local(iconRes = BitwardenDrawable.ic_key),
        relatedLocations = persistentListOf(),
        hasOrganizations = false,
        isInAppUpgradeAvailable = false,
        genericPassword = true,
        requiresReprompt = true,
    )

@Suppress("LongMethod")
private fun idleHandlers(): VaultHandlers = VaultHandlers(
    vaultFilterTypeSelect = { _: VaultFilterType -> },
    selectAddItemTypeClickAction = {},
    addItemClickAction = { _: CreateVaultItemType -> },
    searchIconClickAction = {},
    accountLockClickAction = { _: AccountSummary -> },
    accountLogoutClickAction = { _: AccountSummary -> },
    accountSwitchClickAction = { _: AccountSummary -> },
    addAccountClickAction = {},
    syncAction = {},
    lockAction = {},
    vaultItemClick = {},
    folderClick = {},
    collectionClick = {},
    verificationCodesClick = {},
    loginGroupClick = {},
    cardGroupClick = {},
    identityGroupClick = {},
    secureNoteGroupClick = {},
    genericPasswordGroupClick = {},
    sshKeyGroupClick = {},
    bankAccountGroupClick = {},
    licenseGroupClick = {},
    passportGroupClick = {},
    archiveClick = {},
    trashClick = {},
    tryAgainClick = {},
    dialogDismiss = {},
    overflowOptionClick = {},
    overflowMasterPasswordRepromptSubmit = { _, _ -> },
    masterPasswordRepromptSubmit = { _, _ -> },
    flightRecorderGoToSettingsClick = {},
    dismissFlightRecorderSnackbar = {},
    onShareCipherDecryptionErrorClick = {},
    onShareAllCipherDecryptionErrorsClick = {},
    onKdfUpdatePasswordRepromptSubmit = {},
    onEnabledThirdPartyAutofillClick = {},
    onDismissThirdPartyAutofillDialogClick = {},
    upgradeToPremiumClick = {},
    dismissActionCardClick = {},
    actionCardClick = {},
    sectionHeaderClick = { _: VaultSection -> },
    uriMatchSelected = { _, _ -> },
)

private fun idleEditHandlers(): VaultAddEditCommonHandlers = VaultAddEditCommonHandlers(
    onNameTextChange = {},
    onToggleFavorite = {},
    onToggleMasterPasswordReprompt = {},
    onNotesTextChange = {},
    onPresentOwnerOptions = {},
    onOwnerSelected = {},
    onTooltipClick = {},
    onAddNewCustomFieldClick = { _: CustomFieldType, _: String -> },
    onCustomFieldValueChange = {},
    onCustomFieldActionSelect = { _: CustomFieldAction, _: VaultAddEditState.Custom -> },
    onCollectionSelect = { _: VaultCollection -> },
    onHiddenFieldVisibilityChange = {},
    onSelectOrAddFolderForItem = {},
    onChangeToExistingFolder = {},
    onOnAddFolder = {},
    onDismissBottomSheet = {},
)

private fun idleItemHandlers(): VaultCommonItemTypeHandlers = VaultCommonItemTypeHandlers(
    onRefreshClick = {},
    onCopyCustomHiddenField = {},
    onCopyCustomTextField = {},
    onShowHiddenFieldClick = { _, _ -> },
    onAttachmentDownloadClick = {},
    onAttachmentPreviewClick = {},
    onCopyNotesClick = {},
    onPasswordHistoryClick = {},
    onPremiumRequiredClick = {},
    onUpgradeToPremiumClick = {},
    onGenericReprompt = {},
)

private const val CIPHER_ID: String = "generic-wifi"
private const val OUTPUT: String = "/opt/cursor/artifacts/zh-design/types"
private const val CHIP_OUTPUT: String = "/opt/cursor/artifacts/zh-design/chips"
private const val COPY_OUTPUT: String = "/opt/cursor/artifacts/zh-design/copy-fix"
