package com.earendel.currency.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.earendel.currency.R

@Immutable
data class CurrencyColors(
    val background: Color,
    val text: Color,
    val secondaryText: Color,
    val key: Color,
    val keyActive: Color,
    val button: Color,
    val accent: Color,
    val onAccent: Color
)

private val Accent = Color(0xFFD71921)

private val DarkPalette = CurrencyColors(
    background = Color(0xFF000000),
    text = Color(0xFFFFFFFF),
    secondaryText = Color(0xFFB0B0B0),
    key = Color(0xFF121212),
    keyActive = Color(0xFF383838),
    button = Color(0xFF202020),
    accent = Accent,
    onAccent = Color(0xFFFFFFFF)
)

private val LightPalette = CurrencyColors(
    background = Color(0xFFF2F2F2),
    text = Color(0xFF000000),
    secondaryText = Color(0xFF606060),
    key = Color(0xFFFCFCFC),
    keyActive = Color(0xFFE0E0E0),
    button = Color(0xFFFCFCFC),
    accent = Accent,
    onAccent = Color(0xFFFFFFFF)
)

private val LocalCurrencyColors = staticCompositionLocalOf { DarkPalette }

val NumberFont: FontFamily = FontFamily(Font(R.font.ntype82_regular))

@OptIn(ExperimentalTextApi::class)
val SansFont: FontFamily = FontFamily(
    listOf(400, 500, 600).map { weight ->
        Font(
            resId = R.font.geist_variable,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight))
        )
    }
)

object CurrencyTheme {
    val colors: CurrencyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCurrencyColors.current
}

@Composable
fun CurrencyTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val target = if (darkTheme) DarkPalette else LightPalette
    val spec = tween<Color>(durationMillis = 300)
    val colors = CurrencyColors(
        background = animateColorAsState(target.background, spec, label = "background").value,
        text = animateColorAsState(target.text, spec, label = "text").value,
        secondaryText = animateColorAsState(target.secondaryText, spec, label = "secondary").value,
        key = animateColorAsState(target.key, spec, label = "key").value,
        keyActive = animateColorAsState(target.keyActive, spec, label = "keyActive").value,
        button = animateColorAsState(target.button, spec, label = "button").value,
        accent = animateColorAsState(target.accent, spec, label = "accent").value,
        onAccent = animateColorAsState(target.onAccent, spec, label = "onAccent").value
    )

    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalCurrencyColors provides colors) {
        content()
    }
}

@Composable
fun fixedSp(value: Float): TextUnit = with(LocalDensity.current) { value.dp.toSp() }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
