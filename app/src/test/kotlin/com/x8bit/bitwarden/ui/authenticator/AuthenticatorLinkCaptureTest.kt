package com.x8bit.bitwarden.ui.authenticator

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import com.x8bit.bitwarden.ui.vault.feature.addedit.LoginAuthenticatorLinkCard
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@Config(qualifiers = "zh-rCN-w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthenticatorLinkCaptureTest : BitwardenComposeTest() {
    @Test
    fun `linked row and login card render in light`() {
        capture(AppTheme.LIGHT, "light")
    }

    @Test
    fun `linked row and login card render in dark`() {
        capture(AppTheme.DARK, "dark")
    }

    private fun capture(theme: AppTheme, name: String) {
        File(OUTPUT).mkdirs()
        setContent(theme = theme) {
            Column(
                modifier = Modifier
                    .width(360.dp)
                    .background(BitwardenTheme.colorScheme.background.primary)
                    .padding(16.dp),
            ) {
                AuthenticatorIdentity(
                    row = AuthenticatorRow(
                        id = "cipher-login-1",
                        title = "ada@example.com",
                        notes = "",
                        code = "123 456",
                        nextCode = "654 321",
                        seconds = 18,
                        period = 30,
                        favorite = false,
                        alias = null,
                        linkedLoginId = "login-1",
                        kindLabel = "",
                    ),
                    query = "",
                )
                LoginAuthenticatorLinkCard(
                    totp = "otpauth://totp/Example:ada@example.com" +
                        "?secret=JBSWY3DPEHPK3PXP&issuer=Example",
                    username = "ada@example.com",
                    itemName = "Example",
                    canEdit = true,
                    choices = { emptyList() },
                    onScan = {},
                    onPaste = {},
                    onPick = {},
                    onUnlink = {},
                    onOpen = {},
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
        composeTestRule.onNodeWithText("已关联登录").assertIsDisplayed()
        composeTestRule.onNodeWithText("解除关联").assertIsDisplayed()
        val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(OUTPUT, "authenticator-link-$name.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}

private const val OUTPUT: String = "/opt/cursor/artifacts/zh-design"
