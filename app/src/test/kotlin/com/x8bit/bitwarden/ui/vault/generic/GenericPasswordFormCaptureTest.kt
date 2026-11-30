package com.x8bit.bitwarden.ui.vault.generic

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.button.BitwardenStandardIconButton
import com.bitwarden.ui.platform.components.card.BitwardenWarningCallout
import com.bitwarden.ui.platform.components.field.BitwardenPasswordField
import com.bitwarden.ui.platform.components.field.BitwardenTextField
import com.bitwarden.ui.platform.components.button.BitwardenTextSelectionButton
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.x8bit.bitwarden.ui.authenticator.AuthenticatorCopyBubble
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Light and dark renders of the login form and the generic password screens.
 */
@Config(qualifiers = "zh-rCN-w480dp-h2400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GenericPasswordFormCaptureTest : BitwardenComposeTest() {

    @Test
    fun `captures login and generic password forms in light`() {
        capture(theme = AppTheme.LIGHT, themeName = "light")
    }

    @Test
    fun `captures login and generic password forms in dark`() {
        capture(theme = AppTheme.DARK, themeName = "dark")
    }

    private fun capture(theme: AppTheme, themeName: String) {
        File(OUTPUT).mkdirs()
        setContent(theme = theme) {
            Column(modifier = Modifier.fillMaxWidth()) {
                FormPage(tag = "login-view") { LoginViewPage() }
                FormPage(tag = "login-edit") { LoginEditPage() }
                FormPage(tag = "generic-create") { GenericCreatePage() }
                FormPage(tag = "generic-view") { GenericViewPage() }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.waitForIdle()
        listOf("login-view", "login-edit", "generic-create", "generic-view").forEach { tag ->
            val image = composeTestRule.onNodeWithTag(tag).captureToImage()
            val bitmap = image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            FileOutputStream(File(OUTPUT, "$tag-$themeName.png")).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
        }
    }
}

@Composable
private fun FormPage(
    tag: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BitwardenTheme.colorScheme.background.primary)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
    ) {
        content()
    }
}

@Composable
private fun LoginViewPage() {
    BitwardenTextField(
        label = stringResource(id = BitwardenString.username),
        value = "ada@example.com",
        onValueChange = {},
        readOnly = true,
        cardStyle = CardStyle.Top(dividerPadding = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    BitwardenPasswordField(
        label = stringResource(id = BitwardenString.password),
        value = "correct horse",
        onValueChange = {},
        readOnly = true,
        showPassword = false,
        showPasswordChange = {},
        cardStyle = CardStyle.Bottom,
        modifier = Modifier.fillMaxWidth(),
        actions = {
            BitwardenStandardIconButton(
                vectorIconRes = BitwardenDrawable.ic_copy,
                contentDescription = stringResource(id = BitwardenString.copy_password),
                onClick = {},
            )
        },
    )
    Spacer(modifier = Modifier.height(12.dp))
    BitwardenWarningCallout(
        message = stringResource(id = BitwardenString.zh_password_at_risk),
        actionLabel = stringResource(id = BitwardenString.zh_change_now),
        onActionClick = {},
    )
}

@Composable
private fun LoginEditPage() {
    BitwardenTextField(
        label = stringResource(id = BitwardenString.username),
        value = "ada@example.com",
        onValueChange = {},
        cardStyle = CardStyle.Top(dividerPadding = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    var visible by rememberSaveable { mutableStateOf(false) }
    BitwardenPasswordField(
        label = stringResource(id = BitwardenString.password),
        value = "correct horse",
        onValueChange = {},
        showPassword = visible,
        showPasswordChange = { visible = it },
        cardStyle = CardStyle.Bottom,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(12.dp))
    BitwardenWarningCallout(
        message = stringResource(id = BitwardenString.zh_password_at_risk),
        actionLabel = stringResource(id = BitwardenString.zh_change_now),
        onActionClick = {},
    )
    Spacer(modifier = Modifier.height(12.dp))
    BitwardenTextSelectionButton(
        label = stringResource(id = BitwardenString.my_folder),
        selectedOption = null,
        placeholder = stringResource(id = BitwardenString.no_folder),
        onClick = {},
        cardStyle = CardStyle.Full,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun GenericCreatePage() {
    BitwardenTextField(
        label = stringResource(id = BitwardenString.name),
        value = "门禁密码",
        onValueChange = {},
        cardStyle = CardStyle.Full,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    var visible by rememberSaveable { mutableStateOf(false) }
    BitwardenPasswordField(
        label = stringResource(id = BitwardenString.zh_generic_password_content),
        value = "大门 2580，晚 10 点后从侧门进",
        onValueChange = {},
        showPassword = visible,
        showPasswordChange = { visible = it },
        singleLine = false,
        keyboardType = KeyboardType.Text,
        cardStyle = CardStyle.Full,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    BitwardenTextSelectionButton(
        label = stringResource(id = BitwardenString.my_folder),
        selectedOption = null,
        placeholder = stringResource(id = BitwardenString.no_folder),
        onClick = {},
        cardStyle = CardStyle.Full,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun GenericViewPage() {
    BitwardenTextField(
        label = stringResource(id = BitwardenString.name),
        value = "门禁密码",
        onValueChange = {},
        readOnly = true,
        cardStyle = CardStyle.Full,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    BitwardenPasswordField(
        label = stringResource(id = BitwardenString.zh_generic_password_content),
        value = "大门 2580，晚 10 点后从侧门进",
        onValueChange = {},
        readOnly = true,
        showPassword = false,
        showPasswordChange = {},
        singleLine = false,
        keyboardType = KeyboardType.Text,
        cardStyle = CardStyle.Full,
        modifier = Modifier.fillMaxWidth(),
        actions = {
            BitwardenStandardIconButton(
                vectorIconRes = BitwardenDrawable.ic_copy,
                contentDescription = stringResource(id = BitwardenString.zh_generic_password_copy),
                onClick = {},
            )
        },
    )
    Spacer(modifier = Modifier.height(16.dp))
    AuthenticatorCopyBubble(
        visible = true,
        message = stringResource(id = BitwardenString.zh_generic_password_copied),
    )
}

private const val OUTPUT = "/opt/cursor/artifacts/zh-design"
