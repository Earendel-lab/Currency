package com.earendel.currency.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.earendel.currency.R
import com.earendel.currency.haptics.HapticEvent
import com.earendel.currency.ui.theme.CurrencyTheme
import com.earendel.currency.ui.theme.NumberFont
import com.earendel.currency.ui.theme.fixedSp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val KeyRows = listOf(
    listOf("7", "8", "9"),
    listOf("4", "5", "6"),
    listOf("1", "2", "3"),
    listOf("0", "00", ".")
)

private val KeyGap = 10.dp
private val PillShape = RoundedCornerShape(percent = 50)

@Composable
fun Keypad(
    height: Dp,
    onKey: (String) -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    val haptic = rememberHaptic()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        horizontalArrangement = Arrangement.spacedBy(KeyGap)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(3.1f)
                .fillMaxHeight()
        ) {
            val keySize = minOf((maxWidth - KeyGap * 2) / 3, (maxHeight - KeyGap * 3) / 4)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KeyRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row.forEach { label ->
                            Pressable(
                                onClick = {
                                    haptic(HapticEvent.Key)
                                    onKey(label)
                                },
                                shape = PillShape,
                                color = colors.button,
                                pressedColor = colors.keyActive,
                                modifier = Modifier.size(keySize)
                            ) {
                                AppText(
                                    text = label,
                                    color = colors.text,
                                    fontSize = fixedSp(32f),
                                    fontFamily = NumberFont
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(KeyGap)
        ) {
            Pressable(
                onClick = {
                    haptic(HapticEvent.Action)
                    onClear()
                },
                shape = PillShape,
                color = colors.accent,
                pressedColor = colors.accent,
                description = stringResource(R.string.cd_clear),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AppText(
                    text = "AC",
                    color = colors.onAccent,
                    fontFamily = NumberFont,
                    fontSize = fixedSp(32f)
                )
            }
            DeleteKey(
                onDelete = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DeleteKey(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val currentDelete by rememberUpdatedState(onDelete)
    val currentHaptic by rememberUpdatedState(haptic)
    val source = remember { MutableInteractionSource() }
    val press = rememberPressProgress(source)
    val label = stringResource(R.string.cd_delete)

    Box(
        modifier = modifier
            .graphicsLayer {
                val amount = press.value
                scaleX = 1f - 0.08f * amount
                scaleY = 1f - 0.08f * amount
                alpha = 1f - 0.3f * amount
            }
            .clip(PillShape)
            .drawBehind { drawRect(lerp(colors.button, colors.keyActive, press.value)) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touch = PressInteraction.Press(down.position)
                    source.tryEmit(touch)
                    currentHaptic(HapticEvent.Delete)
                    currentDelete()
                    val repeater = scope.launch {
                        var speed = 300L
                        delay(speed)
                        while (true) {
                            currentHaptic(HapticEvent.Delete)
                            currentDelete()
                            speed = maxOf(50L, (speed * 0.8).toLong())
                            delay(speed)
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        repeater.cancel()
                        source.tryEmit(PressInteraction.Release(touch))
                    }
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick {
                    currentDelete()
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_backspace),
            contentDescription = null,
            modifier = Modifier.size(34.dp),
            colorFilter = ColorFilter.tint(colors.accent)
        )
    }
}