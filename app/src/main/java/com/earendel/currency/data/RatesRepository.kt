package com.earendel.currency.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class RatesRepository(
    private val storage: RatesStorage,
    private val gateway: RatesGateway,
    private val clock: () -> Long = System::currentTimeMillis,
    private val retryDelaysMs: List<Long> = listOf(1_500L),
    private val minAutoIntervalMs: Long = 30_000L,
    private val currenciesIntervalMs: Long = 24 * 60 * 60 * 1000L
) {
    private val loadMutex = Mutex()
    private val stateLock = Mutex()
    private var loaded = false
    private var lastSuccessAt = 0L
    private var currenciesFetchedAt = 0L
    private var inFlight: CompletableDeferred<Boolean>? = null

    private val _snapshot = MutableStateFlow<RatesSnapshot?>(null)
    val snapshot: StateFlow<RatesSnapshot?> = _snapshot.asStateFlow()

    private val _currencies = MutableStateFlow<Map<String, String>>(emptyMap())
    val currencies: StateFlow<Map<String, String>> = _currencies.asStateFlow()

    private val _syncState = MutableStateFlow(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _info = MutableStateFlow(SyncInfo())
    val info: StateFlow<SyncInfo> = _info.asStateFlow()

    suspend fun load() {
        loadMutex.withLock {
            if (loaded) return
            storage.readCurrencies()?.let { _currencies.value = it }
            storage.readRates()?.let { _snapshot.value = it }
            loaded = true
        }
    }

    suspend fun refresh(force: Boolean): Boolean {
        load()
        var shared: CompletableDeferred<Boolean>? = null
        var owned: CompletableDeferred<Boolean>? = null
        stateLock.withLock {
            val current = inFlight
            if (current != null) {
                shared = current
            } else if (force || clock() - lastSuccessAt >= minAutoIntervalMs) {
                owned = CompletableDeferred<Boolean>().also { inFlight = it }
            }
        }
        shared?.let { return it.await() }
        val deferred = owned ?: return true

        var outcome = false
        try {
            outcome = performRefresh()
            return outcome
        } finally {
            withContext(NonCancellable) {
                stateLock.withLock { inFlight = null }
                deferred.complete(outcome)
            }
        }
    }

    private suspend fun performRefresh(): Boolean {
        _syncState.value = SyncState.Syncing
        try {
            var attempt = 0
            while (true) {
                val remote = try {
                    gateway.fetchLatest()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                if (remote != null) {
                    accept(remote)
                    refreshCurrenciesIfDue()
                    lastSuccessAt = clock()
                    _syncState.value = SyncState.Idle
                    return true
                }
                if (attempt >= retryDelaysMs.size) break
                delay(retryDelaysMs[attempt])
                attempt++
            }
            _info.value = _info.value.copy(lastCheckedAt = clock())
            _syncState.value = SyncState.Offline
            return false
        } catch (e: CancellationException) {
            _syncState.value = SyncState.Idle
            throw e
        }
    }

    private suspend fun accept(remote: RemoteRates) {
        val current = _snapshot.value
        val checkedAt = clock()
        if (current == null || remote.snapshot.timestampSeconds >= current.timestampSeconds) {
            storage.writeRates(remote.raw)
            _snapshot.value = remote.snapshot
            _info.value = SyncInfo(lastCheckedAt = checkedAt, source = remote.source)
        } else {
            _info.value = _info.value.copy(lastCheckedAt = checkedAt)
        }
    }

    private suspend fun refreshCurrenciesIfDue() {
        val now = clock()
        if (_currencies.value.isNotEmpty() && now - currenciesFetchedAt < currenciesIntervalMs) return
        try {
            val remote = gateway.fetchCurrencies() ?: return
            storage.writeCurrencies(remote.raw)
            _currencies.value = remote.names
            currenciesFetchedAt = now
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
        }
    }
}
