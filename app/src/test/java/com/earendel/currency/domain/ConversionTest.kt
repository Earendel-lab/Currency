package com.earendel.currency.domain

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConversionTest {

    private val rates = mapOf(
        "usd" to 1.0,
        "sar" to 3.75,
        "inr" to 90.0,
        "idr" to 16000.0
    )

    private val us = NumberFormats(Locale.US)

    @Test
    fun directRate() {
        assertEquals(3.75, ConversionMath.rate(rates, "usd", "sar")!!, 1e-9)
    }

    @Test
    fun crossRateGoesThroughBase() {
        assertEquals(90.0 / 3.75, ConversionMath.rate(rates, "sar", "inr")!!, 1e-9)
    }

    @Test
    fun missingRateReturnsNull() {
        assertNull(ConversionMath.rate(rates, "usd", "zzz"))
        assertNull(ConversionMath.rate(rates + ("bad" to 0.0), "usd", "bad"))
    }

    @Test
    fun resultIsGroupedWithTwoDecimals() {
        assertEquals("3.75", us.result(ConversionMath.convert("1", 3.75)))
        assertEquals("1,234,567.00", us.result(ConversionMath.convert("1234567", 1.0)))
        assertEquals("2.00", us.result(ConversionMath.convert("1.", 2.0)))
        assertEquals("0.00", us.result(BigDecimal.ZERO))
    }

    @Test
    fun tinyResultsKeepSignificantDigits() {
        val value = ConversionMath.convert("1", 1.0 / 16000.0)
        assertEquals("0.000063", us.result(value))
        assertEquals("0.000063", us.plain(value))
    }

    @Test
    fun fractionDigitsAreCapped() {
        assertEquals(8, us.fractionDigitsFor(BigDecimal("0.000000000001")))
        assertEquals(2, us.fractionDigitsFor(BigDecimal("0.5")))
    }

    @Test
    fun rateLineUsesFourDecimalsOrMoreForSmallRates() {
        assertEquals("3.7500", us.rate(3.75))
        assertEquals("16000.0000", us.rate(16000.0))
        assertEquals("0.00641", us.rate(0.0064123))
    }

    @Test
    fun inputIsGroupedAndKeepsTrailingDot() {
        assertEquals("1,234,567.89", us.input("1234567.89"))
        assertEquals("12.", us.input("12."))
        assertEquals("0", us.input("0"))
    }

    @Test
    fun indianLocaleUsesLakhGrouping() {
        val indian = NumberFormats(Locale.forLanguageTag("en-IN"))
        assertEquals("1,23,456.00", indian.result(BigDecimal("123456")))
        assertEquals("12,34,567.50", indian.result(BigDecimal("1234567.5")))
        assertEquals("12,34,567.5", indian.input("1234567.5"))
    }

    @Test
    fun germanLocaleUsesCommaDecimal() {
        val german = NumberFormats(Locale.GERMANY)
        assertEquals("1.234,50", german.result(BigDecimal("1234.5")))
        assertEquals("1.234,5", german.input("1234.5"))
    }

    @Test
    fun nonLatinDigitLocalesStillUseLatinDigits() {
        val arabic = NumberFormats(Locale.forLanguageTag("ar-SA"))
        assertEquals("123", arabic.input("123"))
    }

    @Test
    fun groupingStyleCanBeForced() {
        val indian = NumberFormats(Locale.US, Grouping.Indian)
        assertEquals("12,34,567.50", indian.result(BigDecimal("1234567.5")))
        val international = NumberFormats(Locale.forLanguageTag("en-IN"), Grouping.International)
        assertEquals("1,234,567.50", international.result(BigDecimal("1234567.5")))
    }

    @Test
    fun fixedDecimalsOverrideSmartDigits() {
        assertEquals("1,235", NumberFormats(Locale.US, Grouping.Device, 0).result(BigDecimal("1234.567")))
        assertEquals("1.5000", NumberFormats(Locale.US, Grouping.Device, 4).result(BigDecimal("1.5")))
        assertEquals("0.00", NumberFormats(Locale.US, Grouping.Device, 2).result(BigDecimal("0.000063")))
        assertEquals("3", NumberFormats(Locale.US, Grouping.Device, 0).plain(BigDecimal("2.5")))
    }
}
