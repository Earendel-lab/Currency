package com.earendel.currency

import android.content.Context
import com.earendel.currency.data.NetworkMonitor
import com.earendel.currency.data.RatesCache
import com.earendel.currency.data.RatesRemote
import com.earendel.currency.data.RatesRepository
import com.earendel.currency.data.SettingsStore
import com.earendel.currency.haptics.HapticEngine

class AppContainer(context: Context) {
    val settingsStore = SettingsStore(context)
    val haptics = HapticEngine(context)
    val networkMonitor = NetworkMonitor(context)
    val ratesRepository = RatesRepository(RatesCache(context), RatesRemote())
}
