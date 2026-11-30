package com.x8bit.bitwarden.ui.authenticator

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.field.BitwardenTextField
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.x8bit.bitwarden.data.authenticator.group.AuthenticatorFilterChip
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@Config(qualifiers = "zh-rCN-w360dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthenticatorGroupChipsCaptureTest : BitwardenComposeTest() {
    @Test
    fun `empty groups stay visible and a chip reports its id`() {
        var selected: String? = "unset"
        var edited = false
        setContent {
            AuthenticatorFilterChips(
                chips = sampleChips(),
                selectedId = null,
                onSelect = { selected = it },
                onEdit = { edited = true },
            )
        }
        composeTestRule.onNodeWithText("空组 0").assertIsDisplayed()
        val chipHeight = composeTestRule
            .onNodeWithTag("AuthenticatorFilterChip-all")
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        assertTrue(chipHeight / composeTestRule.density.density >= 40f)
        composeTestRule.onNodeWithText("全部 3").performClick()
        assertNull(selected)
        composeTestRule.onNodeWithText("工作 2").performClick()
        assertEquals("work", selected)
        composeTestRule.onNodeWithTag("AuthenticatorGroupEdit").performClick()
        assertTrue(edited)
    }

    @Test
    fun `renders all and a selected group in light`() {
        capture(AppTheme.LIGHT, "light")
    }

    @Test
    fun `renders all and a selected group in dark`() {
        capture(AppTheme.DARK, "dark")
    }

    private fun capture(theme: AppTheme, name: String) {
        File(OUTPUT).mkdirs()
        setContent(theme = theme) {
            Column(modifier = Modifier.width(360.dp)) {
                GroupPreview(
                    selectedId = null,
                    rows = allRows(),
                    tag = "groups-all",
                )
                GroupPreview(
                    selectedId = "work",
                    rows = workRows(),
                    tag = "groups-selected",
                )
            }
        }
        composeTestRule.waitForIdle()
        save("groups-all", "groups-all-$name")
        save("groups-selected", "groups-selected-$name")
    }

    @androidx.compose.runtime.Composable
    private fun GroupPreview(
        selectedId: String?,
        rows: List<AuthenticatorRow>,
        tag: String,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BitwardenTheme.colorScheme.background.primary)
                .testTag(tag),
        ) {
            BitwardenTextField(
                value = "",
                onValueChange = {},
                label = stringResource(BitwardenString.zh_authenticator_search),
                cardStyle = CardStyle.Full,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth(),
            )
            AuthenticatorFilterChips(
                chips = sampleChips(),
                selectedId = selectedId,
                onSelect = {},
                onEdit = {},
            )
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BitwardenTheme.colorScheme.background.secondary),
            ) {
                rows.forEachIndexed { index, row ->
                    AuthenticatorCard(
                        row = row,
                        query = "",
                        trash = false,
                        showDivider = index != rows.lastIndex,
                        onCopy = {},
                        onEdit = {},
                        onTrash = {},
                        onRestore = {},
                        onDelete = {},
                    )
                }
            }
        }
    }

    private fun save(tag: String, file: String) {
        val image = composeTestRule.onNodeWithTag(tag).captureToImage()
        val bitmap = image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        FileOutputStream(File(OUTPUT, "$file.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun sampleChips() = listOf(
        AuthenticatorFilterChip(null, "", 3),
        AuthenticatorFilterChip("work", "工作", 2),
        AuthenticatorFilterChip("empty", "空组", 0),
        AuthenticatorFilterChip("", "", 1),
    )

    private fun allRows() = listOf(
        sample("mail", "示例邮箱", "公司账号", "123 456", 22),
        sample("vpn", "示例 VPN", "公司", "654 321", 4),
        sample("bank", "示例银行", "", "111 222", 18),
    )

    private fun workRows() = allRows().take(2)

    private fun sample(
        id: String,
        title: String,
        notes: String,
        code: String,
        seconds: Int,
    ) = AuthenticatorRow(
        id = id,
        title = title,
        notes = notes,
        code = code,
        nextCode = null,
        seconds = seconds,
        period = 30,
        favorite = false,
        alias = null,
        kindLabel = "",
    )
}

private const val OUTPUT = "/opt/cursor/artifacts/zh-design"
