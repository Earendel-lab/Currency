package com.earendel.currency.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.earendel.currency.haptics.HapticEngine
import com.earendel.currency.haptics.HapticEvent

val LocalHapticEngine = staticCompositionLocalOf<HapticEngine?> { null }

@Composable
fun rememberHaptic(): (HapticEvent) -> Unit {
    val engine = LocalHapticEngine.current
    return remember(engine) {
        val action: (HapticEvent) -> Unit = { event -> engine?.perform(event) }
        action
    }
}
