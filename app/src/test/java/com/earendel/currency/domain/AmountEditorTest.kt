package com.earendel.currency.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountEditorTest {

    private fun press(vararg keys: String): AmountInput {
        var state = AmountInput()
        for (key in keys) {
            state = when (key) {
                "AC" -> AmountEditor.clear()
                "DEL" -> AmountEditor.delete(state)
                else -> AmountEditor.append(state, key)
            }
        }
        return state
    }

    @Test
    fun initialValueIsOne() {
        assertEquals("1", AmountInput().text)
    }

    @Test
    fun firstDigitReplacesInitialValue() {
        assertEquals("5", press("5").text)
        assertEquals("52", press("5", "2").text)
    }

    @Test
    fun dotAfterInitialStartsDecimal() {
        assertEquals("0.", press(".").text)
        assertEquals("0.5", press(".", "5").text)
    }

    @Test
    fun secondDotIsIgnored() {
        assertEquals("1.2", press("1", ".", "2", ".").text)
    }

    @Test
    fun leadingZerosAreCollapsed() {
        assertEquals("7", press("0", "0", "0", "7").text)
        assertEquals("0", press("AC", "00").text)
        assertEquals("100", press("1", "00").text)
    }

    @Test
    fun deleteRemovesLastCharacter() {
        assertEquals("12", press("1", "2", "3", "DEL").text)
        assertEquals("1", press("1", ".", "DEL").text)
    }

    @Test
    fun deleteDownToEmptyShowsZeroPlaceholder() {
        val state = press("5", "DEL")
        assertEquals("0", state.text)
        assertTrue(state.isPlaceholder)
        assertEquals("0", press("DEL").text)
    }

    @Test
    fun clearResetsAndNextDigitReplaces() {
        assertTrue(press("9", "AC").isPlaceholder)
        assertEquals("4", press("9", "AC", "4").text)
    }

    @Test
    fun inputLengthIsCapped() {
        assertEquals(AmountEditor.MAX_LENGTH, press(*Array(25) { "9" }).text.length)
    }

    @Test
    fun fractionLengthIsCapped() {
        val state = press("1", ".", "1", "2", "3", "4", "5", "6", "7", "8", "9")
        assertEquals("1.12345678", state.text)
    }

    @Test
    fun pasteNormalizesCommonFormats() {
        assertEquals("1234.50", AmountEditor.fromPaste("1,234.50")?.text)
        assertEquals("0.5", AmountEditor.fromPaste(".5")?.text)
        assertEquals("7", AmountEditor.fromPaste("007")?.text)
        assertFalse(AmountEditor.fromPaste("42")!!.replaceOnNextKey)
    }

    @Test
    fun pasteRejectsInvalidInput() {
        assertNull(AmountEditor.fromPaste("abc"))
        assertNull(AmountEditor.fromPaste("1.2.3"))
        assertNull(AmountEditor.fromPaste(""))
        assertNull(AmountEditor.fromPaste("1".repeat(AmountEditor.MAX_LENGTH + 1)))
    }
}
