package com.earendel.currency.ui

import androidx.compose.runtime.Immutable
import com.earendel.currency.data.GroupingStyle
import com.earendel.currency.data.ThemeMode

@Immutable
class ConverterActions(
    val onKey: (String) -> Unit,
    val onDelete: () -> Unit,
    val onClear: () -> Unit,
    val onPaste: (String) -> Unit,
    val onSwap: () -> Unit,
    val onOpenPicker: (PickerTarget) -> Unit,
    val onClosePicker: () -> Unit,
    val onSelectCurrency: (String) -> Unit,
    val onToggleFavorite: (String) -> Unit,
    val onCursor: (Int) -> Unit,
    val onRefresh: () -> Unit,
    val onOpenSettings: () -> Unit
)

@Immutable
class SettingsActions(
    val onClose: () -> Unit,
    val onRefresh: () -> Unit,
    val onThemeMode: (ThemeMode) -> Unit,
    val onDecimals: (Int) -> Unit,
    val onGrouping: (GroupingStyle) -> Unit,
    val onHapticsEnabled: (Boolean) -> Unit,
    val onRefreshOnOpen: (Boolean) -> Unit,
    val onBackgroundRefresh: (Boolean) -> Unit,
    val onStaleHours: (Int) -> Unit
)
