package com.earendel.currency.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import com.earendel.currency.ui.theme.SansFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Path
import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.earendel.currency.ui.theme.NumberFont
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.earendel.currency.R
import com.earendel.currency.data.SyncState
import com.earendel.currency.domain.TextFit
import com.earendel.currency.haptics.HapticEvent
import com.earendel.currency.ui.components.AppText
import com.earendel.currency.ui.components.Keypad
import com.earendel.currency.ui.components.Pressable
import com.earendel.currency.ui.components.plainClickable
import com.earendel.currency.ui.components.rememberHaptic
import com.earendel.currency.ui.theme.CurrencyTheme
import com.earendel.currency.ui.theme.fixedSp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

private val TopNavHeight = 44.dp
private val TopNavSpacing = 10.dp
private val SelectorHeight = 64.dp
private val SelectorSpacing = 20.dp
private val MinDisplayHeight = 284.dp
private val MinKeypadHeight = 300.dp
private val MaxKeypadHeight = 392.dp
private val ScreenPadding = 16.dp
private val MaxContentWidth = 450.dp
private const val CARET_ALLOWANCE = 8f
private const val DIGIT_SHIFT = 0.05f
private const val CARET_ABOVE = 0.74f
private const val CARET_BELOW = 0.04f
private const val INPUT_MAX_SIZE = 60f
private const val INPUT_MIN_SIZE = 26f
private const val RESULT_MAX_SIZE = 68f
private const val RESULT_MIN_SIZE = 28f

@Composable
fun ConverterScreen(
    state: ConverterUiState,
    actions: ConverterActions,
    settingsActions: SettingsActions
) {
    val colors = CurrencyTheme.colors
    val pickerOpen = state.pickerTarget != null

    BackHandler(enabled = pickerOpen) { actions.onClosePicker() }
    BackHandler(enabled = state.settingsOpen) { settingsActions.onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ConverterContent(state = state, actions = actions)

        AnimatedVisibility(
            visible = pickerOpen,
            enter = slideInVertically(tween(320)) { it / 4 } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(260)) { it / 4 } + fadeOut(tween(200))
        ) {
            PickerScreen(
                items = state.currencies,
                onSelect = actions.onSelectCurrency,
                onToggleFavorite = actions.onToggleFavorite,
                onClose = actions.onClosePicker
            )
        }

        AnimatedVisibility(
            visible = state.settingsOpen,
            enter = slideInHorizontally(tween(320)) { it } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(280)) { it } + fadeOut(tween(220))
        ) {
            SettingsScreen(state = state, actions = settingsActions)
        }
    }
}

@Composable
private fun ConverterContent(
    state: ConverterUiState,
    actions: ConverterActions
) {
    val density = LocalDensity.current
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val topInset = with(density) { insets.getTop(density).toDp() }
    val bottomInset = with(density) { insets.getBottom(density).toDp() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxSize()
                .padding(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    top = max(ScreenPadding, topInset),
                    bottom = max(ScreenPadding, bottomInset)
                )
        ) {
            val fixedHeight = TopNavHeight + TopNavSpacing + SelectorHeight + SelectorSpacing
            val keypadHeight = (maxHeight - fixedHeight - MinDisplayHeight)
                .coerceIn(MinKeypadHeight, MaxKeypadHeight)
            val displayHeight = (maxHeight - fixedHeight - keypadHeight)
                .coerceAtLeast(MinDisplayHeight)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                TopNav(state = state, actions = actions)
                Spacer(Modifier.height(TopNavSpacing))
                DisplayArea(
                    state = state,
                    actions = actions,
                    modifier = Modifier.height(displayHeight)
                )
                SelectorRow(state = state, actions = actions)
                Spacer(Modifier.height(SelectorSpacing))
                Keypad(
                    height = keypadHeight,
                    onKey = actions.onKey,
                    onClear = actions.onClear,
                    onDelete = actions.onDelete
                )
            }
        }
    }
}

@Composable
private fun TopNav(
    state: ConverterUiState,
    actions: ConverterActions
) {
    val colors = CurrencyTheme.colors
    val haptic = rememberHaptic()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(TopNavHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LastFetched(state = state) {
            haptic(HapticEvent.Action)
            actions.onRefresh()
        }
        Box(
            modifier = Modifier
                .size(TopNavHeight)
                .plainClickable(stringResource(R.string.cd_settings)) {
                    haptic(HapticEvent.Select)
                    actions.onOpenSettings()
                },
            contentAlignment = Alignment.CenterEnd
        ) {
            Image(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = stringResource(R.string.cd_settings),
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(colors.text)
            )
        }
    }
}

@Composable
private fun LastFetched(state: ConverterUiState, onClick: () -> Unit) {
    val colors = CurrencyTheme.colors
    val context = LocalContext.current
    val millis = state.lastUpdatedMillis
    val text = when {
        millis == null -> stringResource(R.string.no_rates)
        DateUtils.isToday(millis) -> DateFormat.getTimeFormat(context).format(Date(millis))
        else -> DateUtils.formatDateTime(
            context,
            millis,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
    }
    val ink by animateFloatAsState(
        if (state.syncState == SyncState.Syncing) 0.35f else 1f,
        tween(300),
        label = "fetch"
    )
    Box(
        modifier = Modifier
            .height(TopNavHeight)
            .plainClickable(stringResource(R.string.cd_refresh_rates), onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        AppText(
            text = text,
            color = colors.secondaryText.copy(alpha = ink),
            fontSize = 14.sp
        )
    }
}

@Composable
private fun DisplayArea(
    state: ConverterUiState,
    actions: ConverterActions,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Spacer(Modifier.weight(0.2f))
        AmountCard {
            InputRow(state = state, actions = actions)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f).height(1.dp).background(colors.keyActive))
            AppText(text = state.rateLine, color = colors.secondaryText, fontSize = 14.sp)
            Box(Modifier.weight(1f).height(1.dp).background(colors.keyActive))
        }
        Spacer(Modifier.height(8.dp))
        AmountCard {
            ResultRow(state = state, actions = actions)
        }
        Spacer(Modifier.weight(0.8f))
    }
}

@Composable
private fun InputRow(
    state: ConverterUiState,
    actions: ConverterActions
) {
    val colors = CurrencyTheme.colors
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scroll = rememberScrollState()
    val pasteLabel = stringResource(R.string.cd_paste_amount)
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var blink by remember { mutableStateOf(true) }
    var active by rememberSaveable { mutableStateOf(false) }
    var handle by remember { mutableStateOf(false) }
    var touches by remember { mutableStateOf(0) }
    val current by rememberUpdatedState(state)
    val currentActions by rememberUpdatedState(actions)
    val cursorAt = displayIndex(state.inputText, state.cursor, state.groupingSeparator)

    LaunchedEffect(state.inputText, state.cursor) {
        blink = true
        while (true) {
            delay(530)
            blink = !blink
        }
    }
    LaunchedEffect(layout, cursorAt, scroll.maxValue) {
        val result = layout ?: return@LaunchedEffect
        val x = result.getCursorRect(cursorAt.coerceAtMost(result.layoutInput.text.length)).left.toInt()
        if (x < scroll.value) scroll.scrollTo(x)
        else if (x > scroll.value + scroll.viewportSize - 12) scroll.scrollTo(x - scroll.viewportSize + 12)
    }

    LaunchedEffect(state.inputIsPlaceholder, state.inputIsGhost) {
        if (state.inputIsPlaceholder || state.inputIsGhost) {
            active = false
            handle = false
        }
    }
    LaunchedEffect(state.inputText) {
        handle = false
    }
    LaunchedEffect(touches) {
        delay(4000)
        handle = false
    }

    val paste = {
        haptic(HapticEvent.Action)
        readClipboard(context)?.let(currentActions.onPaste)
        Unit
    }
    fun moveTo(position: Offset) {
        val result = layout ?: return
        val offset = result.getOffsetForPosition(Offset(position.x + scroll.value, result.size.height / 2f))
        val index = current.inputText.take(offset).count { it != current.groupingSeparator }
        if (index != current.cursor) haptic(HapticEvent.Select)
        currentActions.onCursor(index)
        active = true
        handle = true
        touches++
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .drawWithContent {
                    drawContent()
                    val result = layout
                    if (result != null && active && handle) {
                        val rect = result.getCursorRect(cursorAt.coerceAtMost(result.layoutInput.text.length))
                        val radius = 9.dp.toPx()
                        val x = rect.left - scroll.value + 1.25.dp.toPx()
                        val em = result.layoutInput.style.fontSize.toPx()
                        val textTop = (size.height - result.size.height) / 2f - result.size.height * DIGIT_SHIFT
                        val tip = textTop + result.firstBaseline + em * CARET_BELOW
                        val centre = tip + radius * 1.414f
                        val side = radius * 0.707f
                        val drop = Path().apply {
                            moveTo(x, tip)
                            lineTo(x + side, centre - side)
                            lineTo(x - side, centre - side)
                            close()
                        }
                        drawPath(drop, colors.accent)
                        drawCircle(colors.accent, radius, Offset(x, centre))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { moveTo(it) }, onLongPress = { paste() })
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ -> moveTo(change.position) }
                }
                .semantics {
                    onLongClick(label = pasteLabel) {
                        paste()
                        true
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val target = TextFit.size(
                characters = state.inputText.length,
                availableWidth = maxWidth.value - CARET_ALLOWANCE,
                maxSize = INPUT_MAX_SIZE,
                minSize = INPUT_MIN_SIZE
            )
            val fontSize by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(200),
                label = "inputSize"
            )
            val faded = state.inputIsPlaceholder || state.inputIsGhost
            val ink by animateFloatAsState(if (faded) 0.3f else 1f, tween(250), label = "ghost")
            Row(modifier = Modifier.horizontalScroll(scroll, enabled = false)) {
                BasicText(
                    text = state.inputText,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { layout = it },
                    style = TextStyle(
                        color = colors.text.copy(alpha = ink),
                        fontSize = fixedSp(fontSize),
                        fontFamily = NumberFont
                    ),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .graphicsLayer { translationY = -size.height * DIGIT_SHIFT }
                        .drawWithContent {
                            drawContent()
                            val result = layout
                            if (result != null && active && blink) {
                                val rect = result.getCursorRect(
                                    cursorAt.coerceAtMost(result.layoutInput.text.length)
                                )
                                val em = result.layoutInput.style.fontSize.toPx()
                                val top = result.firstBaseline - em * CARET_ABOVE
                                drawRoundRect(
                                    color = colors.accent,
                                    topLeft = Offset(rect.left, top),
                                    size = Size(2.5.dp.toPx(), em * (CARET_ABOVE + CARET_BELOW)),
                                    cornerRadius = CornerRadius(2.dp.toPx())
                                )
                            }
                        }
                )
            }
        }
        CodeButton(state.fromCode, stringResource(R.string.from_label), Modifier.height(66.dp)) {
            actions.onOpenPicker(PickerTarget.From)
        }
    }
}

private fun displayIndex(display: String, cursor: Int, separator: Char): Int {
    var seen = 0
    display.forEachIndexed { index, char ->
        if (seen == cursor) return index
        if (char != separator) seen++
    }
    return display.length
}

@Composable
private fun AmountCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(CurrencyTheme.colors.button, RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        content()
    }
}

@Composable
private fun CodeButton(
    code: String,
    label: String,
    modifier: Modifier,
    rise: Boolean = true,
    onClick: () -> Unit
) {
    val haptic = rememberHaptic()
    Row(
        modifier = modifier.plainClickable("$label $code") {
            haptic(HapticEvent.Select)
            onClick()
        },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(1.dp)
                .height(32.dp)
                .background(CurrencyTheme.colors.keyActive)
        )
        Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            CodeText(code, rise = rise)
        }
    }
}

@Composable
private fun CodeText(
    code: String,
    size: Float = 20f,
    color: Color = CurrencyTheme.colors.secondaryText,
    family: FontFamily = SansFont,
    rise: Boolean = true
) {
    AnimatedContent(
        targetState = code,
        transitionSpec = {
            val sign = if (rise) 1 else -1
            (slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it * sign } + fadeIn(tween(260))) togetherWith
                (slideOutVertically(tween(360, easing = FastOutSlowInEasing)) { -it * sign } + fadeOut(tween(200)))
        },
        label = "code"
    ) {
        AppText(
            text = it,
            color = color,
            fontSize = size.sp,
            fontFamily = family,
            fontWeight = if (family == SansFont) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun ResultRow(state: ConverterUiState, actions: ConverterActions) {
    val colors = CurrencyTheme.colors
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val copiedText = stringResource(R.string.copied)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .plainClickable(stringResource(R.string.cd_copy_result)) {
                    haptic(HapticEvent.Success)
                    copyToClipboard(context, state.resultPlain, copiedText)
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val target = TextFit.size(
                characters = state.resultText.length,
                availableWidth = maxWidth.value,
                maxSize = RESULT_MAX_SIZE,
                minSize = RESULT_MIN_SIZE
            )
            val fontSize by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(200),
                label = "resultSize"
            )
            val ink by animateFloatAsState(
                if (state.inputIsGhost || state.inputIsPlaceholder) 0.3f else 1f,
                tween(250),
                label = "resultGhost"
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                AppText(
                    text = state.resultText,
                    color = colors.accent.copy(alpha = ink),
                    fontSize = fixedSp(fontSize),
                    fontFamily = NumberFont,
                    modifier = Modifier.graphicsLayer { translationY = -size.height * DIGIT_SHIFT }
                )
            }
        }
        CodeButton(state.toCode, stringResource(R.string.to_label), Modifier.height(66.dp), rise = false) {
            actions.onOpenPicker(PickerTarget.To)
        }
    }
}

@Composable
private fun SelectorRow(
    state: ConverterUiState,
    actions: ConverterActions
) {
    val haptic = rememberHaptic()
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(SelectorHeight)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PickButton(
                label = stringResource(R.string.from_label),
                code = state.fromCode,
                onClick = {
                    haptic(HapticEvent.Select)
                    actions.onOpenPicker(PickerTarget.From)
                },
                modifier = Modifier.weight(1f)
            )
            PickButton(
                label = stringResource(R.string.to_label),
                code = state.toCode,
                onClick = {
                    haptic(HapticEvent.Select)
                    actions.onOpenPicker(PickerTarget.To)
                },
                modifier = Modifier.weight(1f),
                rise = false
            )
        }
        SwapButton(
            rotation = rotation.value,
            onClick = {
                haptic(HapticEvent.Swap)
                actions.onSwap()
                scope.launch { rotation.animateTo(rotation.targetValue + 180f, tween(360, easing = FastOutSlowInEasing)) }
            },
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun PickButton(
    label: String,
    code: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rise: Boolean = true
) {
    val colors = CurrencyTheme.colors
    Pressable(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.button,
        pressedColor = colors.keyActive,
        description = "$label $code",
        modifier = modifier.fillMaxHeight()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppText(text = label, color = colors.secondaryText, fontSize = 12.sp)
            CodeText(code, 20f, colors.text, NumberFont, rise)
        }
    }
}

@Composable
private fun SwapButton(
    rotation: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    Box(
        modifier = modifier
            .size(48.dp)
            .background(colors.background, CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Pressable(
            onClick = onClick,
            shape = CircleShape,
            color = colors.accent,
            pressedColor = colors.accent,
            description = stringResource(R.string.cd_swap),
            modifier = Modifier.fillMaxSize()
        ) {
            Image(
                painter = painterResource(R.drawable.ic_swap),
                contentDescription = stringResource(R.string.cd_swap),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotation },
                colorFilter = ColorFilter.tint(colors.onAccent)
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String, confirmation: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Currency", text))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, confirmation, Toast.LENGTH_SHORT).show()
    }
}

private fun readClipboard(context: Context): String? {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
