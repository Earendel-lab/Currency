package com.earendel.currency.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class RatesCache(private val context: Context) : RatesStorage {

    override suspend fun readRates(): RatesSnapshot? = withContext(Dispatchers.IO) {
        val cached = readFile(RATES_FILE)?.let(RatesParser::parseRates)
        val bundled = readAsset(RATES_FILE)?.let(RatesParser::parseRates)
        listOfNotNull(cached, bundled).maxByOrNull { it.timestampSeconds }
    }

    override suspend fun readCurrencies(): Map<String, String>? = withContext(Dispatchers.IO) {
        readFile(CURRENCIES_FILE)?.let(RatesParser::parseCurrencies)
            ?: readAsset(CURRENCIES_FILE)?.let(RatesParser::parseCurrencies)
    }

    override suspend fun writeRates(raw: String) =
        withContext(Dispatchers.IO) { writeFile(RATES_FILE, raw) }

    override suspend fun writeCurrencies(raw: String) =
        withContext(Dispatchers.IO) { writeFile(CURRENCIES_FILE, raw) }

    private fun readFile(name: String): String? =
        runCatching { File(context.filesDir, name).takeIf { it.exists() }?.readText() }.getOrNull()

    private fun readAsset(name: String): String? =
        runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()

    private fun writeFile(name: String, content: String) {
        runCatching {
            val target = File(context.filesDir, name)
            val temp = File(context.filesDir, "$name.tmp")
            temp.writeText(content)
            if (!temp.renameTo(target)) {
                target.writeText(content)
                temp.delete()
            }
        }
    }

    private companion object {
        const val RATES_FILE = "rates.json"
        const val CURRENCIES_FILE = "currencies.json"
    }
}
