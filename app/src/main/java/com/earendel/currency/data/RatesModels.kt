package com.earendel.currency.data

data class RatesSnapshot(
    val timestampSeconds: Long,
    val rates: Map<String, Double>
) {
    val timestampMillis: Long get() = timestampSeconds * 1000L
}

enum class SyncState { Idle, Syncing, Offline }

enum class RatesSource { LiveApi, GithubMirror, GithubApi }

data class RemoteRates(
    val raw: String,
    val snapshot: RatesSnapshot,
    val source: RatesSource
)

data class RemoteCurrencies(
    val raw: String,
    val names: Map<String, String>
)

data class SyncInfo(
    val lastCheckedAt: Long? = null,
    val source: RatesSource? = null
)

interface RatesGateway {
    suspend fun fetchLatest(): RemoteRates?
    suspend fun fetchCurrencies(): RemoteCurrencies?
}

interface RatesStorage {
    suspend fun readRates(): RatesSnapshot?
    suspend fun readCurrencies(): Map<String, String>?
    suspend fun writeRates(raw: String)
    suspend fun writeCurrencies(raw: String)
}
