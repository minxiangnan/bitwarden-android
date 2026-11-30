package com.x8bit.bitwarden.ui.vault.feature.item

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.field.BitwardenPasswordField
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@Config(qualifiers = "zh-rCN-w360dp-h400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShownPasswordCaptureTest : BitwardenComposeTest() {

    @Test
    fun `visible secret uses the distinct character style in light`() {
        capture(theme = AppTheme.LIGHT, name = "light")
    }

    @Test
    fun `visible secret uses the distinct character style in dark`() {
        capture(theme = AppTheme.DARK, name = "dark")
    }

    private fun capture(theme: AppTheme, name: String) {
        setContent(theme = theme) {
            BitwardenPasswordField(
                label = "密码",
                value = "Il10O0",
                onValueChange = {},
                readOnly = true,
                showPassword = true,
                showPasswordChange = {},
                cardStyle = CardStyle.Full,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            )
        }
        composeTestRule.onNodeWithText("Il10O0").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(400)
        val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        File(OUTPUT).mkdirs()
        FileOutputStream(File(OUTPUT, "shown-password-$name.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}

private const val OUTPUT: String = "/opt/cursor/artifacts/zh-design/show-password"
