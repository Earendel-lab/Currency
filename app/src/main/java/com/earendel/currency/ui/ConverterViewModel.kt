package com.earendel.currency.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.earendel.currency.CurrencyApp
import com.earendel.currency.data.GroupingStyle
import com.earendel.currency.data.NetworkMonitor
import com.earendel.currency.data.RatesRepository
import com.earendel.currency.data.RatesSnapshot
import com.earendel.currency.data.SettingsStore
import com.earendel.currency.data.SyncInfo
import com.earendel.currency.data.SyncState
import com.earendel.currency.data.ThemeMode
import com.earendel.currency.data.UserSettings
import com.earendel.currency.domain.AmountEditor
import com.earendel.currency.domain.AmountInput
import com.earendel.currency.domain.ConversionMath
import com.earendel.currency.domain.Grouping
import com.earendel.currency.domain.NumberFormats
import com.earendel.currency.haptics.HapticEngine
import com.earendel.currency.haptics.HapticEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Locale

class ConverterViewModel(
    private val repository: RatesRepository,
    private val settingsStore: SettingsStore,
    private val haptics: HapticEngine,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val amount = MutableStateFlow(AmountInput())
    private val overlays = MutableStateFlow(Overlays())
    private val loaded = MutableStateFlow(false)

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(TICK_MS)
        }
    }

    private val environment = combine(
        settingsStore.settings,
        repository.snapshot,
        repository.currencies,
        repository.syncState,
        repository.info
    ) { settings, snapshot, currencies, syncState, info ->
        Environment(settings, snapshot, currencies, syncState, info)
    }

    val uiState: StateFlow<ConverterUiState> = combine(
        environment,
        amount,
        overlays,
        loaded,
        ticker
    ) { env, amountInput, overlay, isLoaded, now ->
        buildState(env, amountInput, overlay, isLoaded, now)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ConverterUiState())

    init {
        viewModelScope.launch {
            repository.load()
            loaded.value = true
            if (settingsStore.settings.first().refreshOnOpen) {
                repository.refresh(force = true)
            }
        }
        viewModelScope.launch {
            networkMonitor.availability().filter { it }.collect {
                if (repository.syncState.value == SyncState.Offline) {
                    repository.refresh(force = true)
                }
            }
        }
    }

    fun onForeground() {
        viewModelScope.launch {
            if (settingsStore.settings.first().refreshOnOpen) {
                repository.refresh(force = false)
            }
        }
    }

    fun onKey(key: String) = amount.update { AmountEditor.append(it, key) }

    fun onCursor(index: Int) = amount.update { AmountEditor.moveCursor(it, index) }

    fun onDelete() = amount.update { AmountEditor.delete(it) }

    fun onClear() {
        amount.value = AmountEditor.clear()
    }

    fun onPaste(text: String) {
        AmountEditor.fromPaste(text)?.let { amount.value = it }
    }

    fun onSwap() {
        viewModelScope.launch {
            val settings = settingsStore.settings.first()
            settingsStore.setPair(settings.to, settings.from)
        }
    }

    fun onOpenPicker(target: PickerTarget) {
        overlays.value = Overlays(picker = target)
    }

    fun onClosePicker() {
        overlays.value = Overlays()
    }

    fun onOpenSettings() {
        overlays.value = Overlays(settingsOpen = true)
    }

    fun onCloseSettings() {
        overlays.value = Overlays()
    }

    fun onSelectCurrency(code: String) {
        val target = overlays.value.picker ?: return
        viewModelScope.launch {
            val settings = settingsStore.settings.first()
            val pair = when (target) {
                PickerTarget.From ->
                    if (code == settings.to) code to settings.from else code to settings.to
                PickerTarget.To ->
                    if (code == settings.from) settings.to to code else settings.from to code
            }
            settingsStore.setPair(pair.first, pair.second)
            overlays.value = Overlays()
        }
    }

    fun onToggleFavorite(code: String) {
        viewModelScope.launch {
            val favorites = settingsStore.settings.first().favorites
            settingsStore.setFavorites(if (code in favorites) favorites - code else favorites + code)
        }
    }

    fun onRefresh() {
        viewModelScope.launch {
            val success = repository.refresh(force = true)
            haptics.perform(if (success) HapticEvent.Success else HapticEvent.Error)
        }
    }

    fun onSetThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun onSetDecimals(decimals: Int) {
        viewModelScope.launch { settingsStore.setDecimals(decimals) }
    }

    fun onSetGrouping(style: GroupingStyle) {
        viewModelScope.launch { settingsStore.setGrouping(style) }
    }

    fun onSetHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHapticsEnabled(enabled) }
    }

    fun onSetRefreshOnOpen(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setRefreshOnOpen(enabled) }
    }

    fun onSetBackgroundRefresh(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setBackgroundRefresh(enabled) }
    }

    fun onSetStaleHours(hours: Int) {
        viewModelScope.launch { settingsStore.setStaleAfterHours(hours) }
    }

    private fun buildState(
        env: Environment,
        input: AmountInput,
        overlay: Overlays,
        isLoaded: Boolean,
        now: Long
    ): ConverterUiState {
        val settings = env.settings
        val formats = NumberFormats(
            locale = Locale.getDefault(),
            grouping = when (settings.grouping) {
                GroupingStyle.Device -> Grouping.Device
                GroupingStyle.International -> Grouping.International
                GroupingStyle.Indian -> Grouping.Indian
            },
            fixedDecimals = settings.decimals.takeIf { it >= 0 }
        )
        val rates = env.snapshot?.rates.orEmpty()
        val rate = ConversionMath.rate(rates, settings.from, settings.to)

        val resultValue = rate?.let { ConversionMath.convert(input.text, it) } ?: BigDecimal.ZERO
        val rateLine = "1 ${settings.from.uppercase()} = " +
            (rate?.let { formats.rate(it) } ?: "---") + " ${settings.to.uppercase()}"

        val items = env.currencies
            .filterKeys { rates.isEmpty() || rates.containsKey(it) }
            .map { (code, name) -> CurrencyItem(code, name, code in settings.favorites) }
            .sortedWith(compareByDescending<CurrencyItem> { it.favorite }.thenBy { it.code })

        val updatedMillis = env.snapshot?.timestampMillis?.takeIf { it > 0L }
        val staleAfterMs = settings.staleAfterHours * 60L * 60L * 1000L

        return ConverterUiState(
            ready = isLoaded,
            inputText = formats.input(input.text),
            inputIsPlaceholder = input.isPlaceholder,
            inputIsGhost = input.isGhost,
            cursor = input.cursor,
            groupingSeparator = formats.groupingSeparator,
            resultText = formats.result(resultValue),
            resultPlain = formats.plain(resultValue),
            rateLine = rateLine,
            fromCode = settings.from.uppercase(),
            toCode = settings.to.uppercase(),
            darkOverride = when (settings.themeMode) {
                ThemeMode.System -> null
                ThemeMode.Dark -> true
                ThemeMode.Light -> false
            },
            lastUpdatedMillis = updatedMillis,
            nowMillis = now,
            stale = updatedMillis == null || now - updatedMillis > staleAfterMs,
            syncState = env.syncState,
            info = env.info,
            settings = settings,
            pickerTarget = overlay.picker,
            settingsOpen = overlay.settingsOpen,
            currencies = items
        )
    }

    private data class Overlays(
        val picker: PickerTarget? = null,
        val settingsOpen: Boolean = false
    )

    private data class Environment(
        val settings: UserSettings,
        val snapshot: RatesSnapshot?,
        val currencies: Map<String, String>,
        val syncState: SyncState,
        val info: SyncInfo
    )

    companion object {
        private const val TICK_MS = 60_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CurrencyApp
                val container = app.container
                ConverterViewModel(
                    container.ratesRepository,
                    container.settingsStore,
                    container.haptics,
                    container.networkMonitor
                )
            }
        }
    }
}
