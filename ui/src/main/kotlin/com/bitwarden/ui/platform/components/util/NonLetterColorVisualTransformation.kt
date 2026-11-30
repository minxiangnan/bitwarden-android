package com.bitwarden.ui.platform.components.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * Returns the [VisualTransformation] that alters the output of the text in an input field by
 * applying different colors to the digits and special characters. Ambiguous glyphs (0/O and
 * 1/l/I) get a separate color or underline so they stay readable in the mono password font.
 */
@Composable
fun nonLetterColorVisualTransformation(
    digitColor: Color = BitwardenTheme.colorScheme.text.codeBlue,
    specialCharacterColor: Color = BitwardenTheme.colorScheme.text.codePink,
    ambiguousColor: Color = BitwardenTheme.colorScheme.text.codePink,
): VisualTransformation =
    remember(digitColor, specialCharacterColor, ambiguousColor) {
        NonLetterColorVisualTransformation(
            digitColor = digitColor,
            specialCharacterColor = specialCharacterColor,
            ambiguousColor = ambiguousColor,
        )
    }

/**
 * Style for one revealed secret character. Digits and symbols keep their colors. `0` is
 * underlined, `O`/`o`/`I` use [ambiguousColor], and `l` is underlined so they do not look alike.
 */
fun secretCharacterStyle(
    char: Char,
    digitColor: Color,
    specialCharacterColor: Color,
    ambiguousColor: Color,
): SpanStyle? = when (char) {
    '0' -> SpanStyle(color = digitColor, textDecoration = TextDecoration.Underline)
    'O', 'o', 'I' -> SpanStyle(color = ambiguousColor)
    'l' -> SpanStyle(textDecoration = TextDecoration.Underline)
    else -> when {
        char.isDigit() -> SpanStyle(color = digitColor)
        !char.isLetter() -> SpanStyle(color = specialCharacterColor)
        else -> null
    }
}

/**
 * Alters the visual output of the text in an input field.
 *
 * Numbers use [digitColor], other symbols use [specialCharacterColor], and ambiguous letters
 * use [ambiguousColor] or an underline.
 */
private class NonLetterColorVisualTransformation(
    private val digitColor: Color,
    private val specialCharacterColor: Color,
    private val ambiguousColor: Color,
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(
            buildTransformedAnnotatedString(text.toString()),
            OffsetMapping.Identity,
        )

    private fun buildTransformedAnnotatedString(text: String): AnnotatedString {
        val builder = AnnotatedString.Builder()
        text.toCharArray().forEach { char ->
            val style = secretCharacterStyle(
                char = char,
                digitColor = digitColor,
                specialCharacterColor = specialCharacterColor,
                ambiguousColor = ambiguousColor,
            )
            if (style == null) {
                builder.append(char)
            } else {
                builder.withStyle(style) { append(char) }
            }
        }
        return builder.toAnnotatedString()
    }
}
