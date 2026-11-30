package com.x8bit.bitwarden.ui.platform.update

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesFormatTest {

    @Test
    fun `keeps line breaks and drops markdown markers`() {
        val notes = releaseNotesAnnotated(
            "**粗体** 和 `代码`\r\n# 标题\n- 第一条\n看 [这里](https://example.com)",
        )

        assertEquals("粗体 和 代码\n标题\n• 第一条\n看 这里", notes.text)
        assertTrue(notes.spanStyles.any { span -> span.item.fontWeight == FontWeight.Bold })
    }
}
