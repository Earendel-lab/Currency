package com.earendel.currency.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatesParserTest {

    @Test
    fun parsesRatesAndLowercasesCodes() {
        val json = """{"timestamp":1797724808,"base":"USD","rates":{"AED":3.6725,"SAR":3.75,"BAD":"x","ZERO":0}}"""
        val snapshot = RatesParser.parseRates(json)!!
        assertEquals(1797724808L, snapshot.timestampSeconds)
        assertEquals(3.75, snapshot.rates["sar"]!!, 1e-9)
        assertEquals(3.6725, snapshot.rates["aed"]!!, 1e-9)
        assertFalse(snapshot.rates.containsKey("bad"))
        assertFalse(snapshot.rates.containsKey("zero"))
    }

    @Test
    fun rejectsPayloadsWithoutRates() {
        assertNull(RatesParser.parseRates("""{"error":true}"""))
        assertNull(RatesParser.parseRates("not json"))
        assertNull(RatesParser.parseRates("""{"rates":{}}"""))
    }

    @Test
    fun missingTimestampDefaultsToZero() {
        assertEquals(0L, RatesParser.parseRates("""{"rates":{"USD":1}}""")!!.timestampSeconds)
    }

    @Test
    fun currenciesAreFilteredAndLowercased() {
        val json = """{"USD":"United States Dollar","BTC":"Bitcoin","XAU":"Gold Ounce","SAR":"Saudi Riyal"}"""
        val currencies = RatesParser.parseCurrencies(json)!!
        assertEquals("Saudi Riyal", currencies["sar"])
        assertTrue(currencies.containsKey("usd"))
        assertFalse(currencies.containsKey("btc"))
        assertFalse(currencies.containsKey("xau"))
    }

    @Test
    fun currenciesWithoutBaseAreRejected() {
        assertNull(RatesParser.parseCurrencies("""{"SAR":"Saudi Riyal"}"""))
        assertNull(RatesParser.parseCurrencies("[]"))
    }
}
