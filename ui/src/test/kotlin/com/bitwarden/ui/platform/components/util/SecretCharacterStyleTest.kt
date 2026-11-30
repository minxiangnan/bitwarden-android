package com.bitwarden.ui.platform.components.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecretCharacterStyleTest {

    private val digit = Color.Blue
    private val symbol = Color.Red
    private val ambiguous = Color.Magenta

    @Test
    fun `zero is underlined and letter O is colored without an underline`() {
        val zero = secretCharacterStyle('0', digit, symbol, ambiguous)
        val letter = secretCharacterStyle('O', digit, symbol, ambiguous)
        assertEquals(TextDecoration.Underline, zero?.textDecoration)
        assertEquals(digit, zero?.color)
        assertEquals(ambiguous, letter?.color)
        assertNull(letter?.textDecoration)
    }

    @Test
    fun `one stays a digit while l is underlined and I is colored`() {
        val one = secretCharacterStyle('1', digit, symbol, ambiguous)
        val ell = secretCharacterStyle('l', digit, symbol, ambiguous)
        val eye = secretCharacterStyle('I', digit, symbol, ambiguous)
        assertEquals(digit, one?.color)
        assertNull(one?.textDecoration)
        assertEquals(TextDecoration.Underline, ell?.textDecoration)
        assertEquals(ambiguous, eye?.color)
    }
}
