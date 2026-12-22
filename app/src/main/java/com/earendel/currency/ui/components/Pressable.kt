package com.earendel.currency.ui.components

import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role

@Composable
fun Pressable(
    onClick: () -> Unit,
    shape: Shape,
    color: Color,
    pressedColor: Color,
    modifier: Modifier = Modifier,
    description: String? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val press = rememberPressProgress(interactionSource)
    Box(
        modifier = modifier
            .graphicsLayer {
                val amount = press.value
                scaleX = 1f - 0.08f * amount
                scaleY = 1f - 0.08f * amount
                alpha = 1f - 0.3f * amount
            }
            .clip(shape)
            .drawBehind { drawRect(lerp(color, pressedColor, press.value)) }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = description,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun rememberPressProgress(source: InteractionSource): State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(source) {
        var down: Job? = null
        var up: Job? = null
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    up?.cancel()
                    down = launch { progress.animateTo(1f, tween(70)) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val pending = down
                    up = launch {
                        pending?.join()
                        progress.animateTo(0f, tween(220))
                    }
                }
            }
        }
    }
    return progress.asState()
}

@Composable
fun Modifier.plainClickable(
    description: String? = null,
    onClick: () -> Unit
): Modifier = this.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClickLabel = description,
    role = Role.Button,
    onClick = onClick
)