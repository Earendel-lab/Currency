package com.earendel.currency.domain

import java.math.BigDecimal

object ConversionMath {
    fun rate(rates: Map<String, Double>, from: String, to: String): Double? {
        val fromRate = rates[from] ?: return null
        val toRate = rates[to] ?: return null
        if (fromRate <= 0.0 || toRate <= 0.0) return null
        return toRate / fromRate
    }

    fun convert(amount: String, rate: Double): BigDecimal {
        val normalized = if (amount.endsWith(".")) amount + "0" else amount
        val parsed = normalized.toBigDecimalOrNull() ?: BigDecimal.ZERO
        return parsed.multiply(BigDecimal.valueOf(rate))
    }
}
