package com.earendel.currency.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class RatesRemote(
    private val liveEndpoint: String = DEFAULT_LIVE_ENDPOINT,
    private val mirrorBase: String = DEFAULT_MIRROR_BASE,
    private val githubApiFile: String = DEFAULT_GITHUB_API_FILE
) : RatesGateway {

    override suspend fun fetchLatest(): RemoteRates? = coroutineScope {
        val live = async { fetchFrom(RatesSource.LiveApi) }
        val mirror = async { fetchFrom(RatesSource.GithubMirror) }
        val best = listOfNotNull(live.await(), mirror.await()).maxWithOrNull(
            compareBy<RemoteRates>(
                { it.snapshot.timestampSeconds },
                { it.source == RatesSource.LiveApi }
            )
        )
        best ?: fetchFrom(RatesSource.GithubApi)
    }

    override suspend fun fetchCurrencies(): RemoteCurrencies? {
        return try {
            val raw = get("$mirrorBase/currencies.json?t=${nonce()}", emptyMap())
            RatesParser.parseCurrencies(raw)?.let { RemoteCurrencies(raw, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun fetchFrom(source: RatesSource): RemoteRates? {
        return try {
            val raw = when (source) {
                RatesSource.LiveApi -> get(
                    "$liveEndpoint?t=${nonce()}",
                    mapOf("Accept" to "application/json")
                )
                RatesSource.GithubMirror -> get(
                    "$mirrorBase/rates.json?t=${nonce()}",
                    mapOf("Accept" to "application/json")
                )
                RatesSource.GithubApi -> get(
                    githubApiFile,
                    mapOf(
                        "Accept" to "application/vnd.github.raw+json",
                        "X-GitHub-Api-Version" to "2022-11-28"
                    )
                )
            }
            RatesParser.parseRates(raw)?.let { RemoteRates(raw, it, source) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun get(url: String, headers: Map<String, String>): String =
        withContext(Dispatchers.IO) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.useCaches = false
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Cache-Control", "no-cache, no-store")
                connection.setRequestProperty("Pragma", "no-cache")
                headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }

    private fun nonce(): Long = System.currentTimeMillis() / 1000L

    companion object {
        const val DEFAULT_LIVE_ENDPOINT = "https://curency.pages.dev/api/rates"
        const val DEFAULT_MIRROR_BASE = "https://raw.githubusercontent.com/Earendel-lab/Currency/main"
        const val DEFAULT_GITHUB_API_FILE =
            "https://api.github.com/repos/Earendel-lab/Currency/contents/rates.json?ref=main"
        private const val USER_AGENT = "Currency-Android"
        private const val TIMEOUT_MS = 6_000
    }
}
