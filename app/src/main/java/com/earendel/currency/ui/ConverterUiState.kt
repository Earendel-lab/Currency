package com.earendel.currency.ui

import androidx.compose.runtime.Immutable
import com.earendel.currency.data.SyncInfo
import com.earendel.currency.data.SyncState
import com.earendel.currency.data.UserSettings

enum class PickerTarget { From, To }

@Immutable
data class CurrencyItem(
    val code: String,
    val name: String,
    val favorite: Boolean
)

@Immutable
data class ConverterUiState(
    val ready: Boolean = false,
    val inputText: String = "1",
    val inputIsPlaceholder: Boolean = false,
    val inputIsGhost: Boolean = true,
    val cursor: Int = 1,
    val groupingSeparator: Char = ',',
    val resultText: String = "0.00",
    val resultPlain: String = "0",
    val rateLine: String = "",
    val fromCode: String = "USD",
    val toCode: String = "SAR",
    val darkOverride: Boolean? = null,
    val lastUpdatedMillis: Long? = null,
    val nowMillis: Long = 0L,
    val stale: Boolean = false,
    val syncState: SyncState = SyncState.Idle,
    val info: SyncInfo = SyncInfo(),
    val settings: UserSettings = UserSettings(),
    val pickerTarget: PickerTarget? = null,
    val settingsOpen: Boolean = false,
    val currencies: List<CurrencyItem> = emptyList()
)
