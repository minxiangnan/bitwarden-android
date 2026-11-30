package com.x8bit.bitwarden.ui.platform.update

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.bitwarden.ui.platform.feature.settings.appearance.model.AppTheme
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The update dialog keeps its actions on screen when the release notes are long.
 */
@Config(qualifiers = "zh-rCN-w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpdatePromptDialogTest : BitwardenComposeTest() {

    @Test
    fun `captures a long release note in light`() {
        showPrompt(theme = AppTheme.LIGHT)
        assertActionsVisible()
        composeTestRule.onNodeWithTag("UpdateExpand").assertIsDisplayed()
        saveDialog(name = "update-prompt-light")
    }

    @Test
    fun `captures a long release note in dark`() {
        showPrompt(theme = AppTheme.DARK)
        assertActionsVisible()
        saveDialog(name = "update-prompt-dark")
    }

    @Test
    fun `captures download progress in light`() {
        setContent(theme = AppTheme.LIGHT) {
            UpdatePromptDialog(
                currentVersion = "1.1.7",
                version = "1.1.8",
                notes = LONG_NOTES,
                downloading = true,
                progress = 0.42f,
                onUpdate = {},
                onLater = {},
                onIgnore = {},
            )
        }
        composeTestRule.waitForIdle()
        assertActionsVisible()
        saveDialog(name = "update-progress-light")
    }

    @Test
    fun `captures a failed download in dark`() {
        setContent(theme = AppTheme.DARK) {
            UpdatePromptDialog(
                currentVersion = "1.1.7",
                version = "1.1.8",
                notes = LONG_NOTES,
                failure = AppUpdateMessage.FAILED,
                onUpdate = {},
                onLater = {},
                onIgnore = {},
            )
        }
        composeTestRule.waitForIdle()
        assertActionsVisible()
        saveDialog(name = "update-failed-dark")
    }

    @Test
    fun `expanded notes stay behind the action buttons`() {
        showPrompt(theme = AppTheme.LIGHT)
        composeTestRule.onNodeWithTag("UpdateExpand").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("UpdateNotes").assertIsDisplayed()
        assertActionsVisible()
    }

    @Config(qualifiers = "zh-rCN-w320dp-h480dp", fontScale = 1.5f)
    @Test
    fun `buttons stay visible on a small screen with large text`() {
        showPrompt(theme = AppTheme.LIGHT)
        assertActionsVisible()
    }

    @Config(qualifiers = "zh-rCN-w640dp-h320dp-land", fontScale = 1.3f)
    @Test
    fun `buttons stay visible in landscape`() {
        showPrompt(theme = AppTheme.LIGHT)
        assertActionsVisible()
    }

    private fun showPrompt(theme: AppTheme) {
        setContent(theme = theme) {
            UpdatePromptDialog(
                currentVersion = "1.1.7",
                version = "1.1.8",
                notes = LONG_NOTES,
                onUpdate = {},
                onLater = {},
                onIgnore = {},
            )
        }
        composeTestRule.waitForIdle()
    }

    private fun assertActionsVisible() {
        val dialog = composeTestRule.onNodeWithTag("UpdatePrompt").fetchSemanticsNode()
        val update = composeTestRule.onNodeWithTag("UpdateNow").fetchSemanticsNode()
        val later = composeTestRule.onNodeWithTag("UpdateLater").fetchSemanticsNode()
        composeTestRule.onNodeWithTag("UpdateNow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("UpdateLater").assertIsDisplayed()
        val dialogBounds = dialog.boundsInRoot
        listOf(update, later).forEach { node ->
            val bounds = node.boundsInRoot
            assertTrue(bounds.top >= dialogBounds.top)
            assertTrue(bounds.bottom <= dialogBounds.bottom + 1f)
        }
    }

    private fun saveDialog(name: String) {
        File(OUTPUT).mkdirs()
        val image = composeTestRule.onNode(isDialog()).captureToImage()
        val bitmap = image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        FileOutputStream(File(OUTPUT, "$name.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}

private const val OUTPUT: String = "/opt/cursor/artifacts/zh-design"

private val LONG_NOTES: String = buildString {
    appendLine("# 1.1.8")
    appendLine()
    appendLine("更新说明收进可滚动区域，**立即更新** 和 `稍后` 固定在底部。")
    appendLine()
    appendLine("- 说明默认只显示前几行")
    appendLine("- 点 [展开全部](https://example.com) 后仍可滚动")
    appendLine()
    repeat(times = 30) { index ->
        appendLine("第 ${index + 1} 行：这是一段故意写长的发布说明，用来确认按钮留在屏幕里。")
    }
}
