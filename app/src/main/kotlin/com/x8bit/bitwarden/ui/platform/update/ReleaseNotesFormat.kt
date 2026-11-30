package com.x8bit.bitwarden.ui.platform.update

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Turns a GitHub release body into text that keeps line breaks and a few Markdown markers.
 * Headings and `**bold**` are bold, `` `code` `` is monospaced, and `[label](url)` keeps the label.
 */
internal fun releaseNotesAnnotated(raw: String): AnnotatedString {
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
    return buildAnnotatedString {
        normalized.lineSequence().forEachIndexed { index, line ->
            if (index > 0) append('\n')
            appendReleaseLine(line)
        }
    }
}

private fun AnnotatedString.Builder.appendReleaseLine(line: String) {
    val heading = HEADING.find(line)
    if (heading != null && heading.range.first == 0) {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            appendInline(heading.groupValues[1])
        }
        return
    }
    val bullet = BULLET.find(line)
    if (bullet != null && bullet.range.first == 0) {
        append("• ")
        appendInline(bullet.groupValues[1])
        return
    }
    appendInline(line)
}

private fun AnnotatedString.Builder.appendInline(text: String) {
    var index = 0
    while (index < text.length) {
        index = when {
            text.startsWith("**", index) -> appendWrapped(
                text = text,
                start = index,
                marker = "**",
                style = SpanStyle(fontWeight = FontWeight.Bold),
            )
            text.startsWith("__", index) -> appendWrapped(
                text = text,
                start = index,
                marker = "__",
                style = SpanStyle(fontWeight = FontWeight.Bold),
            )
            text.startsWith("`", index) -> appendWrapped(
                text = text,
                start = index,
                marker = "`",
                style = SpanStyle(fontFamily = FontFamily.Monospace),
            )
            text.startsWith("[", index) -> appendLinkOrChar(text, index)
            else -> appendChar(text, index)
        }
    }
}

private fun AnnotatedString.Builder.appendWrapped(
    text: String,
    start: Int,
    marker: String,
    style: SpanStyle,
): Int {
    val end = text.indexOf(marker, start + marker.length)
    if (end < 0) return appendChar(text, start)
    withStyle(style) {
        append(text.substring(start + marker.length, end))
    }
    return end + marker.length
}

private fun AnnotatedString.Builder.appendLinkOrChar(text: String, start: Int): Int {
    val labelEnd = text.indexOf("](", start + 1)
    val urlEnd = if (labelEnd >= 0) text.indexOf(')', labelEnd + 2) else -1
    if (labelEnd < 0 || urlEnd < 0) return appendChar(text, start)
    append(text.substring(start + 1, labelEnd))
    return urlEnd + 1
}

private fun AnnotatedString.Builder.appendChar(text: String, index: Int): Int {
    append(text[index])
    return index + 1
}

private val HEADING: Regex = Regex("""^#{1,6}\s+(.*)$""")
private val BULLET: Regex = Regex("""^\s*[-*]\s+(.*)$""")
