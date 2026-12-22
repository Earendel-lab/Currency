package com.earendel.currency

import android.app.Application
import com.earendel.currency.work.RatesSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class CurrencyApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        applicationScope.launch {
            container.settingsStore.settings.collect {
                container.haptics.update(it.hapticsEnabled)
            }
        }
        applicationScope.launch {
            container.settingsStore.settings
                .map { it.backgroundRefresh }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        RatesSyncScheduler.schedule(this@CurrencyApp)
                    } else {
                        RatesSyncScheduler.cancel(this@CurrencyApp)
                    }
                }
        }
    }
}
