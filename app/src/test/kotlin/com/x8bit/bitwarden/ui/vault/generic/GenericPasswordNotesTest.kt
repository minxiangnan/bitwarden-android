package com.x8bit.bitwarden.ui.vault.generic

import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GenericPasswordNotesTest {

    @Test
    fun `plain notes stay plain`() {
        val split = splitGenericPassword("just a note")
        assertFalse(split.isGeneric)
        assertEquals("just a note", split.text)
    }

    @Test
    fun `other trailer keys do not become a generic password`() {
        val notes = "keep me\n[[bwmeta:1]]{\"zh.totp.group\":\"work\"}"
        val split = splitGenericPassword(notes)
        assertFalse(split.isGeneric)
        assertEquals(notes, split.text)
    }

    @Test
    fun `generic marker stores the text and keeps unknown keys`() {
        val notes = "wifi password\nsecond line\n" +
            "[[bwmeta:1]]{\"zh.kind\":\"generic\",\"zh.extra\":1}"
        val split = splitGenericPassword(notes)
        assertTrue(split.isGeneric)
        assertEquals("wifi password\nsecond line", split.text)
        assertEquals(JsonPrimitive(1), split.extras["zh.extra"])
        val joined = joinGenericPassword(text = split.text, extras = split.extras)
        val again = splitGenericPassword(joined)
        assertTrue(again.isGeneric)
        assertEquals(split.text, again.text)
        assertEquals(JsonPrimitive(1), again.extras["zh.extra"])
    }

    @Test
    fun `summary uses the first line`() {
        assertEquals("wifi password", genericPasswordSummary("wifi password\nsecond"))
        val long = "a".repeat(90)
        assertEquals("a".repeat(80) + "…", genericPasswordSummary(long))
    }

    @Test
    fun `catalog trailer is hidden and is not a generic password`() {
        val notes = "[[bwmeta:1]]{\"zh.totp.catalog\":\"groups\"}"
        assertTrue(isVaultHiddenRecord(notes))
        assertFalse(splitGenericPassword(notes).isGeneric)
        assertFalse(isVaultHiddenRecord("plain note"))
    }

    @Test
    fun `memory keeps generic passwords and hidden records apart`() {
        GenericPasswordMemory.forget("hidden-id")
        GenericPasswordMemory.forget("generic-id")
        GenericPasswordMemory.hide("hidden-id")
        GenericPasswordMemory.remember("generic-id", text = "secret")
        assertTrue(GenericPasswordMemory.isHidden("hidden-id"))
        assertFalse(GenericPasswordMemory.isGeneric("hidden-id"))
        assertTrue(GenericPasswordMemory.isGeneric("generic-id"))
        assertFalse(GenericPasswordMemory.isHidden("generic-id"))
        GenericPasswordMemory.remember("hidden-id", text = "now generic")
        assertFalse(GenericPasswordMemory.isHidden("hidden-id"))
        assertTrue(GenericPasswordMemory.isGeneric("hidden-id"))
        GenericPasswordMemory.forget("hidden-id")
        GenericPasswordMemory.forget("generic-id")
    }

    @Test
    fun `empty generic password still writes the marker`() {
        val joined = joinGenericPassword(text = "  ")
        val split = splitGenericPassword(joined)
        assertTrue(split.isGeneric)
        assertEquals("", split.text)
        assertTrue(split.extras.isEmpty())
    }
}
