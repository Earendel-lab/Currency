package com.earendel.currency.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TextFitTest {

    @Test
    fun shrinksToFitAvailableWidth() {
        assertEquals(40f, TextFit.size(12, 240f, 52f, 24f), 0.001f)
    }

    @Test
    fun neverExceedsMaximum() {
        assertEquals(52f, TextFit.size(3, 240f, 52f, 24f), 0.001f)
    }

    @Test
    fun neverGoesBelowMinimum() {
        assertEquals(24f, TextFit.size(40, 240f, 52f, 24f), 0.001f)
    }

    @Test
    fun emptyTextUsesMaximum() {
        assertEquals(52f, TextFit.size(0, 240f, 52f, 24f), 0.001f)
    }
}
