package com.x8bit.bitwarden.ui.authenticator

import android.graphics.Bitmap
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@Config(qualifiers = "zh-rCN-w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthenticatorMoveGroupTest : BitwardenComposeTest() {
    @Test
    fun `overflow keeps one move item and does not list groups`() {
        setContent {
            AuthenticatorCard(
                row = sampleRow(),
                query = "",
                trash = false,
                canAssign = true,
                onCopy = {},
                onEdit = {},
                onTrash = {},
                onRestore = {},
                onDelete = {},
            )
        }
        composeTestRule.onNodeWithTag("AuthenticatorOverflow").performClick()
        composeTestRule.onNodeWithText("移动到分组").assertIsDisplayed()
        composeTestRule.onNodeWithText("移到工作").assertDoesNotExist()
        composeTestRule.onNodeWithText("工作").assertDoesNotExist()
        composeTestRule.onNodeWithText("移出分组").assertDoesNotExist()
    }

    @Test
    fun `sheet lists other groups and can leave the current group`() {
        var assigned: String? = "unset"
        setContent(theme = AppTheme.LIGHT) {
            AssignGroupDialog(
                name = "示例邮箱",
                groups = sampleGroups(),
                currentGroupId = "work",
                onDismiss = {},
                onAssign = { assigned = it },
            )
        }
        composeTestRule.onNodeWithText("移动到分组").assertIsDisplayed()
        composeTestRule.onNodeWithText("生活").assertIsDisplayed()
        composeTestRule.onNodeWithText("工作").assertDoesNotExist()
        composeTestRule.onNodeWithText("移到生活").assertDoesNotExist()
        composeTestRule.onNodeWithText("移出分组").performClick()
        assertNull(assigned)
    }

    @Test
    fun `ungrouped sheet lists every group and has no leave action`() {
        var assigned: String? = null
        setContent {
            AssignGroupDialog(
                name = "示例邮箱",
                groups = sampleGroups().take(2),
                currentGroupId = null,
                onDismiss = {},
                onAssign = { assigned = it },
            )
        }
        composeTestRule.onNodeWithText("移出分组").assertDoesNotExist()
        composeTestRule.onNodeWithText("生活").performClick()
        assertEquals("life", assigned)
    }

    @Test
    fun `a long group list scrolls`() {
        setContent {
            AssignGroupDialog(
                name = "示例邮箱",
                groups = longGroups(),
                currentGroupId = "work",
                onDismiss = {},
                onAssign = {},
            )
        }
        composeTestRule.onNodeWithText("购物").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("工作").assertDoesNotExist()
    }

    @Test
    fun `renders the move sheet`() {
        File(OUTPUT).mkdirs()
        setContent(theme = AppTheme.LIGHT) {
            AssignGroupDialog(
                name = "示例邮箱",
                groups = sampleGroups(),
                currentGroupId = "work",
                onDismiss = {},
                onAssign = {},
                modifier = Modifier.width(360.dp),
            )
        }
        composeTestRule.waitForIdle()
        val bitmap = composeTestRule
            .onNodeWithTag("AuthenticatorMoveSheet")
            .captureToImage()
            .asAndroidBitmap()
        FileOutputStream(File(OUTPUT, "move-group-light.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}

private fun sampleRow() = AuthenticatorRow(
    id = "mail",
    title = "示例邮箱",
    notes = "",
    code = "123 456",
    nextCode = null,
    seconds = 20,
    period = 30,
    favorite = false,
    alias = null,
    groupId = "work",
    kindLabel = "",
)

private fun sampleGroups() = listOf(
    "work" to "工作",
    "life" to "生活",
    "bank" to "银行",
    "game" to "游戏",
    "travel" to "旅行",
)

private fun longGroups() = sampleGroups() + listOf(
    "money" to "财务",
    "social" to "社交",
    "study" to "学习",
    "shop" to "购物",
)

private const val OUTPUT = "/opt/cursor/artifacts/zh-design"
