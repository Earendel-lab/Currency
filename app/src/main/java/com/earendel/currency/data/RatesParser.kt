package com.earendel.currency.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

object RatesParser {

    private val json = Json { ignoreUnknownKeys = true }

    private val blacklist = setOf(
        "btc", "eth", "ltc", "xrp", "bch", "dot", "link", "xlm", "ada", "bnb", "usdt", "ust",
        "sol", "matic", "xag", "xau", "xpd", "xpt", "std", "ves", "byr", "cup", "zrn"
    )

    fun parseRates(text: String): RatesSnapshot? {
        val root = parseObject(text) ?: return null
        val ratesObject = (root["rates"] as? JsonObject) ?: return null
        val rates = HashMap<String, Double>(ratesObject.size)
        for ((code, element) in ratesObject) {
            val value = (element as? JsonPrimitive)?.doubleOrNull ?: continue
            if (value > 0.0) rates[code.lowercase()] = value
        }
        if (rates.isEmpty()) return null
        val timestamp = (root["timestamp"] as? JsonPrimitive)?.longOrNull ?: 0L
        return RatesSnapshot(timestamp, rates)
    }

    fun parseCurrencies(text: String): Map<String, String>? {
        val root = parseObject(text) ?: return null
        val result = LinkedHashMap<String, String>(root.size)
        for ((code, element) in root) {
            val name = (element as? JsonPrimitive)?.takeIf { it.isString }?.content ?: continue
            val key = code.lowercase()
            if (key !in blacklist) result[key] = name
        }
        return result.takeIf { it.containsKey("usd") }
    }

    private fun parseObject(text: String): JsonObject? =
        runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
}
