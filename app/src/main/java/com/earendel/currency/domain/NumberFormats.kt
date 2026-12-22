package com.earendel.currency.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

enum class Grouping { Device, International, Indian }

class NumberFormats(
    locale: Locale = Locale.getDefault(),
    grouping: Grouping = Grouping.Device,
    private val fixedDecimals: Int? = null
) {

    private val latinLocale: Locale = runCatching {
        Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("nu", "latn").build()
    }.getOrDefault(locale)

    private val symbols = DecimalFormatSymbols.getInstance(latinLocale)
    private val decimalSeparator: Char = symbols.decimalSeparator
    val groupingSeparator: Char = symbols.groupingSeparator
    private val secondaryGroupSize: Int = when (grouping) {
        Grouping.Indian -> 2
        Grouping.International -> 3
        Grouping.Device -> if (locale.country in INDIAN_GROUPING_COUNTRIES) 2 else 3
    }

    fun fractionDigitsFor(value: BigDecimal): Int {
        fixedDecimals?.let { return it }
        val magnitude = value.abs()
        if (magnitude.signum() == 0 || magnitude >= SMALL_THRESHOLD) return 2
        return (leadingZeros(magnitude) + 2).coerceIn(2, MAX_RESULT_DIGITS)
    }

    fun result(value: BigDecimal): String {
        val digits = fractionDigitsFor(value)
        val format = NumberFormat.getNumberInstance(latinLocale).apply {
            minimumFractionDigits = digits
            maximumFractionDigits = digits
            roundingMode = RoundingMode.HALF_UP
            isGroupingUsed = false
        }
        val raw = format.format(value)
        val separatorIndex = raw.lastIndexOf(decimalSeparator)
        val integerPart = if (separatorIndex >= 0) raw.substring(0, separatorIndex) else raw
        val fractionPart = if (separatorIndex >= 0) raw.substring(separatorIndex) else ""
        val negative = integerPart.startsWith("-")
        val digitsOnly = if (negative) integerPart.substring(1) else integerPart
        return (if (negative) "-" else "") + group(digitsOnly) + fractionPart
    }

    fun plain(value: BigDecimal): String =
        value.setScale(fractionDigitsFor(value), RoundingMode.HALF_UP).toPlainString()

    fun input(text: String): String {
        val integerPart = text.substringBefore('.').ifEmpty { "0" }
        val grouped = group(integerPart)
        return if (text.contains('.')) grouped + decimalSeparator + text.substringAfter('.') else grouped
    }

    fun rate(rate: Double): String {
        val value = BigDecimal.valueOf(rate)
        val digits = maxOf(4, leadingZeros(value) + 3).coerceAtMost(MAX_RATE_DIGITS)
        return value.setScale(digits, RoundingMode.HALF_UP).toPlainString()
    }

    private fun group(digits: String): String {
        if (digits.length <= PRIMARY_GROUP_SIZE) return digits
        val head = digits.dropLast(PRIMARY_GROUP_SIZE)
        val tail = digits.takeLast(PRIMARY_GROUP_SIZE)
        val parts = head.reversed().chunked(secondaryGroupSize).map { it.reversed() }.reversed()
        return parts.joinToString(groupingSeparator.toString()) + groupingSeparator + tail
    }

    private fun leadingZeros(value: BigDecimal): Int {
        if (value.signum() == 0 || value >= BigDecimal.ONE) return 0
        return (value.scale() - value.precision()).coerceAtLeast(0)
    }

    private companion object {
        val SMALL_THRESHOLD: BigDecimal = BigDecimal("0.01")
        val INDIAN_GROUPING_COUNTRIES = setOf("IN", "BD", "NP", "PK")
        const val PRIMARY_GROUP_SIZE = 3
        const val MAX_RESULT_DIGITS = 8
        const val MAX_RATE_DIGITS = 10
    }
}
