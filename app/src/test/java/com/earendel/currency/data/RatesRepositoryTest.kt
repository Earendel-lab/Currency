package com.earendel.currency.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatesRepositoryTest {

    private class FakeStorage(
        var rates: RatesSnapshot? = null,
        var currencies: Map<String, String>? = null
    ) : RatesStorage {
        val writtenRates = mutableListOf<String>()
        val writtenCurrencies = mutableListOf<String>()
        override suspend fun readRates() = rates
        override suspend fun readCurrencies() = currencies
        override suspend fun writeRates(raw: String) {
            writtenRates += raw
        }
        override suspend fun writeCurrencies(raw: String) {
            writtenCurrencies += raw
        }
    }

    private class FakeGateway(
        var latest: List<RemoteRates?> = emptyList(),
        var currencies: RemoteCurrencies? = null
    ) : RatesGateway {
        var latestCalls = 0
        var currencyCalls = 0
        override suspend fun fetchLatest(): RemoteRates? {
            val index = minOf(latestCalls, latest.size - 1)
            latestCalls++
            return latest.getOrNull(index)
        }
        override suspend fun fetchCurrencies(): RemoteCurrencies? {
            currencyCalls++
            return currencies
        }
    }

    private fun snapshot(ts: Long, vararg rates: Pair<String, Double>) =
        RatesSnapshot(ts, mapOf("usd" to 1.0) + rates)

    private fun remote(ts: Long, source: RatesSource = RatesSource.LiveApi) =
        RemoteRates("raw-$ts", snapshot(ts, "sar" to 3.75), source)

    private var now = 1_000_000L

    private fun repo(storage: RatesStorage, gateway: RatesGateway) = RatesRepository(
        storage = storage,
        gateway = gateway,
        clock = { now },
        retryDelaysMs = listOf(1_000L),
        minAutoIntervalMs = 30_000L
    )

    @Test
    fun loadExposesCachedData() = runTest {
        val storage = FakeStorage(rates = snapshot(100, "sar" to 3.7), currencies = mapOf("usd" to "Dollar"))
        val repository = repo(storage, FakeGateway())
        repository.load()
        assertEquals(100L, repository.snapshot.value?.timestampSeconds)
        assertEquals("Dollar", repository.currencies.value["usd"])
    }

    @Test
    fun successfulRefreshReplacesCacheAndRecordsSource() = runTest {
        val storage = FakeStorage(rates = snapshot(100))
        val gateway = FakeGateway(latest = listOf(remote(200, RatesSource.GithubMirror)))
        val repository = repo(storage, gateway)
        assertTrue(repository.refresh(force = true))
        assertEquals(200L, repository.snapshot.value?.timestampSeconds)
        assertEquals(listOf("raw-200"), storage.writtenRates)
        assertEquals(RatesSource.GithubMirror, repository.info.value.source)
        assertEquals(now, repository.info.value.lastCheckedAt)
        assertEquals(SyncState.Idle, repository.syncState.value)
    }

    @Test
    fun failedRefreshKeepsCacheAndGoesOfflineAfterRetry() = runTest {
        val storage = FakeStorage(rates = snapshot(100))
        val gateway = FakeGateway(latest = listOf(null))
        val repository = repo(storage, gateway)
        assertFalse(repository.refresh(force = true))
        assertEquals(2, gateway.latestCalls)
        assertEquals(100L, repository.snapshot.value?.timestampSeconds)
        assertEquals(SyncState.Offline, repository.syncState.value)
        assertTrue(storage.writtenRates.isEmpty())
        assertNull(repository.info.value.source)
    }

    @Test
    fun retrySucceedsOnSecondAttempt() = runTest {
        val gateway = FakeGateway(latest = listOf(null, remote(300)))
        val repository = repo(FakeStorage(rates = snapshot(100)), gateway)
        assertTrue(repository.refresh(force = true))
        assertEquals(2, gateway.latestCalls)
        assertEquals(300L, repository.snapshot.value?.timestampSeconds)
    }

    @Test
    fun olderRemoteDataNeverReplacesNewerCache() = runTest {
        val storage = FakeStorage(rates = snapshot(500))
        val gateway = FakeGateway(latest = listOf(remote(400)))
        val repository = repo(storage, gateway)
        assertTrue(repository.refresh(force = true))
        assertEquals(500L, repository.snapshot.value?.timestampSeconds)
        assertTrue(storage.writtenRates.isEmpty())
        assertEquals(SyncState.Idle, repository.syncState.value)
    }

    @Test
    fun automaticRefreshIsThrottledButForceIsNot() = runTest {
        val gateway = FakeGateway(latest = listOf(remote(200), remote(201), remote(202)))
        val repository = repo(FakeStorage(rates = snapshot(100)), gateway)
        assertTrue(repository.refresh(force = false))
        assertEquals(1, gateway.latestCalls)
        now += 10_000
        assertTrue(repository.refresh(force = false))
        assertEquals(1, gateway.latestCalls)
        assertTrue(repository.refresh(force = true))
        assertEquals(2, gateway.latestCalls)
        now += 31_000
        assertTrue(repository.refresh(force = false))
        assertEquals(3, gateway.latestCalls)
    }

    @Test
    fun concurrentRefreshesShareOneFetch() = runTest {
        val gateway = FakeGateway(latest = listOf(remote(200)))
        val repository = repo(FakeStorage(rates = snapshot(100)), gateway)
        val results = listOf(
            async { repository.refresh(force = true) },
            async { repository.refresh(force = true) },
            async { repository.refresh(force = true) }
        ).awaitAll()
        assertEquals(listOf(true, true, true), results)
        assertEquals(1, gateway.latestCalls)
    }

    @Test
    fun currenciesAreFetchedWhenMissingAndStoredOnce() = runTest {
        val storage = FakeStorage(rates = snapshot(100))
        val gateway = FakeGateway(
            latest = listOf(remote(200), remote(201)),
            currencies = RemoteCurrencies("c-raw", mapOf("usd" to "Dollar", "sar" to "Riyal"))
        )
        val repository = repo(storage, gateway)
        repository.refresh(force = true)
        repository.refresh(force = true)
        assertEquals(1, gateway.currencyCalls)
        assertEquals(listOf("c-raw"), storage.writtenCurrencies)
        assertEquals("Riyal", repository.currencies.value["sar"])
    }
}
