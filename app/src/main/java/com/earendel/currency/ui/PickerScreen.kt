package com.earendel.currency.ui

import com.earendel.currency.ui.theme.NumberFont
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.earendel.currency.R
import com.earendel.currency.haptics.HapticEvent
import com.earendel.currency.ui.components.AppText
import com.earendel.currency.ui.components.BackButton
import com.earendel.currency.ui.components.plainClickable
import com.earendel.currency.ui.components.rememberHaptic
import com.earendel.currency.ui.components.segmentShape
import com.earendel.currency.ui.theme.CurrencyTheme
import com.earendel.currency.ui.theme.SansFont

@Composable
fun PickerScreen(
    items: List<CurrencyItem>,
    onSelect: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    val haptic = rememberHaptic()
    var query by rememberSaveable { mutableStateOf("") }

    val filtered = remember(items, query) {
        val needle = query.trim().lowercase()
        items.filter { needle.isEmpty() || it.code.contains(needle) || it.name.lowercase().contains(needle) }
    }
    val (favorites, others) = filtered.partition { it.favorite }
    val favoritesTitle = stringResource(R.string.favorites)
    val othersTitle = stringResource(R.string.all_currencies)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) { detectTapGestures { } }
            .imePadding()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(stringResource(R.string.cd_back)) {
                haptic(HapticEvent.Select)
                onClose()
            }
            AppText(
                text = stringResource(R.string.select_country),
                color = colors.text,
                fontSize = 24.sp,
                fontFamily = NumberFont
            )
        }

        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = colors.text, fontSize = 16.sp, fontFamily = SansFont),
            cursorBrush = SolidColor(colors.text),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { field ->
                Row(
                    modifier = Modifier
                        .background(colors.key, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallIcon(R.drawable.ic_search)
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            AppText(
                                text = stringResource(R.string.search_hint),
                                color = colors.secondaryText,
                                fontSize = 16.sp
                            )
                        }
                        field()
                    }
                    if (query.isNotEmpty()) {
                        Box(Modifier.plainClickable(stringResource(R.string.cd_clear)) { query = "" }) {
                            SmallIcon(R.drawable.ic_close)
                        }
                    }
                }
            }
        )

        if (filtered.isEmpty()) {
            AppText(
                text = stringResource(R.string.no_results),
                color = colors.secondaryText,
                fontSize = 14.sp,
                modifier = Modifier.padding(4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
            )
        ) {
            group(favoritesTitle, favorites, onSelect, onToggleFavorite, haptic)
            group(othersTitle, others, onSelect, onToggleFavorite, haptic)
        }
    }
}

private fun LazyListScope.group(
    title: String,
    entries: List<CurrencyItem>,
    onSelect: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    haptic: (HapticEvent) -> Unit
) {
    if (entries.isEmpty()) return
    item(key = title) {
        AppText(
            text = title,
            color = CurrencyTheme.colors.secondaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .animateItem()
                .padding(start = 4.dp, top = 8.dp, bottom = 6.dp)
        )
    }
    itemsIndexed(entries, key = { _, entry -> entry.code }) { index, entry ->
        CurrencyRow(
            item = entry,
            modifier = Modifier
                .animateItem()
                .clip(segmentShape(index, entries.size)),
            onSelect = {
                haptic(HapticEvent.Select)
                onSelect(entry.code)
            },
            onToggleFavorite = {
                haptic(HapticEvent.Toggle)
                onToggleFavorite(entry.code)
            }
        )
    }
}

@Composable
private fun SmallIcon(icon: Int) {
    Image(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        colorFilter = ColorFilter.tint(CurrencyTheme.colors.text)
    )
}

@Composable
private fun CurrencyRow(
    item: CurrencyItem,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    val pop = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(item.favorite) }
    LaunchedEffect(item.favorite) {
        if (seen != item.favorite) {
            seen = item.favorite
            pop.snapTo(0.5f)
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.key)
            .clickable(onClick = onSelect)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(colors.text.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = item.code.uppercase(),
                color = colors.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        AppText(
            text = item.name,
            color = colors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            singleLine = false,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .plainClickable(stringResource(R.string.cd_favorite), onToggleFavorite)
                .padding(12.dp)
        ) {
            Image(
                painter = painterResource(
                    if (item.favorite) R.drawable.ic_star_filled else R.drawable.ic_star_outline
                ),
                contentDescription = null,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    },
                colorFilter = ColorFilter.tint(if (item.favorite) colors.accent else colors.secondaryText)
            )
        }
    }
}
