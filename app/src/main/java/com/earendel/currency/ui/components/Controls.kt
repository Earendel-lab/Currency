package com.earendel.currency.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.earendel.currency.ui.theme.CurrencyTheme

fun segmentShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 18.dp else 4.dp
    val bottom = if (index == count - 1) 18.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

@Composable
fun NothingSwitch(checked: Boolean) {
    val colors = CurrencyTheme.colors
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 350f),
        label = "switch"
    )
    Canvas(modifier = Modifier.size(width = 40.dp, height = 28.dp)) {
        val fraction = progress.coerceIn(0f, 1f)
        val radius = size.height / 2f
        drawRoundRect(
            color = lerp(colors.keyActive, colors.text, fraction),
            cornerRadius = CornerRadius(radius)
        )
        drawCircle(
            color = lerp(Color.White, colors.background, fraction),
            radius = 12.dp.toPx(),
            center = Offset(radius + (size.width - size.height) * progress, radius)
        )
    }
}

@Composable
fun RadioMark(selected: Boolean) {
    val color = CurrencyTheme.colors.text
    val progress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 400f),
        label = "radio"
    )
    Canvas(modifier = Modifier.size(22.dp)) {
        val unit = size.width / 24f
        val width = (2f + 5f * progress.coerceIn(0f, 1.2f)) * unit
        drawCircle(color, radius = 10f * unit - width / 2f, style = Stroke(width))
    }
}

@Composable
fun BackButton(description: String, onClick: () -> Unit) {
    val colors = CurrencyTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .plainClickable(description, onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Image(
            painter = painterResource(com.earendel.currency.R.drawable.ic_back),
            contentDescription = description,
            modifier = Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(colors.text)
        )
    }
}
