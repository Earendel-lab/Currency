package com.earendel.currency

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.earendel.currency.ui.ConverterActions
import com.earendel.currency.ui.ConverterScreen
import com.earendel.currency.ui.ConverterViewModel
import com.earendel.currency.ui.SettingsActions
import com.earendel.currency.ui.components.LocalHapticEngine
import com.earendel.currency.ui.theme.CurrencyTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ConverterViewModel by viewModels { ConverterViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val haptics = (application as CurrencyApp).container.haptics

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val dark = state.darkOverride ?: isSystemInDarkTheme()
            val actions = remember(viewModel) {
                ConverterActions(
                    onKey = viewModel::onKey,
                    onDelete = viewModel::onDelete,
                    onClear = viewModel::onClear,
                    onPaste = viewModel::onPaste,
                    onCursor = viewModel::onCursor,
                    onSwap = viewModel::onSwap,
                    onOpenPicker = viewModel::onOpenPicker,
                    onClosePicker = viewModel::onClosePicker,
                    onSelectCurrency = viewModel::onSelectCurrency,
                    onToggleFavorite = viewModel::onToggleFavorite,
                    onRefresh = viewModel::onRefresh,
                    onOpenSettings = viewModel::onOpenSettings
                )
            }
            val settingsActions = remember(viewModel) {
                SettingsActions(
                    onClose = viewModel::onCloseSettings,
                    onRefresh = viewModel::onRefresh,
                    onThemeMode = viewModel::onSetThemeMode,
                    onDecimals = viewModel::onSetDecimals,
                    onGrouping = viewModel::onSetGrouping,
                    onHapticsEnabled = viewModel::onSetHapticsEnabled,
                    onRefreshOnOpen = viewModel::onSetRefreshOnOpen,
                    onBackgroundRefresh = viewModel::onSetBackgroundRefresh,
                    onStaleHours = viewModel::onSetStaleHours
                )
            }
            CompositionLocalProvider(LocalHapticEngine provides haptics) {
                CurrencyTheme(darkTheme = dark) {
                    ConverterScreen(
                        state = state,
                        actions = actions,
                        settingsActions = settingsActions
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForeground()
    }
}
