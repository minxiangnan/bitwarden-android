package com.x8bit.bitwarden.ui.platform.feature.vaultunlockednavbar

import android.graphics.Bitmap
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.navigation.BitwardenBottomAppBar
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import com.x8bit.bitwarden.ui.platform.feature.vaultunlockednavbar.model.VaultUnlockedNavBarTab
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@Config(qualifiers = "zh-rCN-w360dp-h120dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VaultUnlockedNavBarCaptureTest : BitwardenComposeTest() {
    @Test
    fun `renders the four tabs with authenticator selected`() {
        File(OUTPUT).mkdirs()
        setContent(theme = AppTheme.LIGHT) {
            BitwardenBottomAppBar(
                navigationItems = persistentListOf(
                    VaultUnlockedNavBarTab.Vault(labelRes = BitwardenString.vault),
                    VaultUnlockedNavBarTab.Authenticator,
                    VaultUnlockedNavBarTab.Generator,
                    VaultUnlockedNavBarTab.Settings(),
                ),
                selectedItem = VaultUnlockedNavBarTab.Authenticator,
                onClick = {},
                modifier = Modifier
                    .width(360.dp)
                    .testTag("nav-bar"),
            )
        }
        composeTestRule.onNodeWithText("密码库").assertExists()
        composeTestRule.onNodeWithText("验证器").assertExists()
        composeTestRule.onNodeWithText("生成器").assertExists()
        composeTestRule.onNodeWithText("设置").assertExists()
        composeTestRule.waitForIdle()
        val bitmap = composeTestRule.onNodeWithTag("nav-bar").captureToImage().asAndroidBitmap()
        FileOutputStream(File(OUTPUT, "nav-bar-light.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}

private const val OUTPUT = "/opt/cursor/artifacts/zh-design"
