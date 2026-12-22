package com.earendel.currency.ui

import com.earendel.currency.ui.components.RadioMark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import com.earendel.currency.ui.theme.NumberFont
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.earendel.currency.R
import com.earendel.currency.data.GroupingStyle
import com.earendel.currency.data.RatesSource
import com.earendel.currency.data.SyncState
import com.earendel.currency.data.ThemeMode
import com.earendel.currency.data.UserSettings
import com.earendel.currency.haptics.HapticEvent
import com.earendel.currency.ui.components.AppText
import com.earendel.currency.ui.components.BackButton
import com.earendel.currency.ui.components.NothingSwitch
import com.earendel.currency.ui.components.plainClickable
import com.earendel.currency.ui.components.rememberHaptic
import com.earendel.currency.ui.components.segmentShape
import com.earendel.currency.ui.theme.CurrencyTheme
import java.util.Date

private const val SOURCE_CODE_URL = "https://github.com/Earendel-lab/Currency"
private const val WEBSITE_URL = "https://curency.pages.dev/"
private const val RATES_URL = "https://openexchangerates.org/"
private const val LICENSE_URL = "https://github.com/Earendel-lab/Currency/blob/main/LICENSE"
private const val DEVELOPER_URL = "https://earendel.pages.dev/"
private val DECIMAL_CHOICES = listOf(UserSettings.DECIMALS_AUTO, 0, 2, 4)
private val STALE_CHOICES = listOf(1, 3, 6)

@Composable
fun SettingsScreen(
    state: ConverterUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val colors = CurrencyTheme.colors
    val haptic = rememberHaptic()
    val context = LocalContext.current
    val settings = state.settings
    val scroll = rememberScrollState()
    val collapsed = with(LocalDensity.current) { (scroll.value / 56.dp.toPx()).coerceIn(0f, 1f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(stringResource(R.string.cd_back)) {
                haptic(HapticEvent.Select)
                actions.onClose()
            }
            AppText(
                text = stringResource(R.string.settings_title),
                color = colors.text,
                fontSize = 20.sp,
                fontFamily = NumberFont,
                modifier = Modifier.alpha(collapsed)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppText(
                text = stringResource(R.string.settings_title),
                color = colors.text,
                fontSize = 36.sp,
                fontFamily = NumberFont,
                modifier = Modifier
                    .padding(top = 0.dp, bottom = 4.dp)
                    .alpha(1f - collapsed)
            )

            Section(stringResource(R.string.section_appearance)) {
                val themes = listOf(
                    Triple(ThemeMode.System, R.string.theme_system, R.drawable.ic_auto),
                    Triple(ThemeMode.Light, R.string.theme_light, R.drawable.ic_sun),
                    Triple(ThemeMode.Dark, R.string.theme_dark, R.drawable.ic_moon)
                )
                themes.forEachIndexed { index, (mode, label, icon) ->
                    val selected = settings.themeMode == mode
                    Segment(index, themes.size, onClick = {
                        haptic(HapticEvent.Select)
                        actions.onThemeMode(mode)
                    }) {
                        SettingRow(stringResource(label), icon = icon) {
                            RadioMark(selected)
                        }
                    }
                }
            }

            Section(stringResource(R.string.section_display)) {
                Segment(0, 2) {
                    ChoiceRow(
                        label = stringResource(R.string.decimals),
                        icon = R.drawable.ic_decimals,
                        options = listOf(stringResource(R.string.decimals_auto), "0", "2", "4"),
                        selectedIndex = DECIMAL_CHOICES.indexOf(settings.decimals).coerceAtLeast(0),
                        onSelect = {
                            haptic(HapticEvent.Select)
                            actions.onDecimals(DECIMAL_CHOICES[it])
                        }
                    )
                }
                Segment(1, 2) {
                    ChoiceRow(
                        label = stringResource(R.string.grouping),
                        icon = R.drawable.ic_grouping,
                        options = listOf(
                            stringResource(R.string.grouping_device),
                            stringResource(R.string.grouping_international),
                            stringResource(R.string.grouping_indian)
                        ),
                        selectedIndex = settings.grouping.ordinal,
                        onSelect = {
                            haptic(HapticEvent.Select)
                            actions.onGrouping(GroupingStyle.entries[it])
                        }
                    )
                }
            }

            Section(stringResource(R.string.section_feedback)) {
                Segment(0, 1) {
                    ToggleRow(
                        label = stringResource(R.string.haptics),
                        hint = stringResource(R.string.haptics_hint),
                        icon = R.drawable.ic_vibration,
                        checked = settings.hapticsEnabled
                    ) {
                        actions.onHapticsEnabled(it)
                        if (it) haptic(HapticEvent.Toggle)
                    }
                }
            }

            Section(stringResource(R.string.section_data)) {
                Segment(0, 7) {
                    SettingRow(stringResource(R.string.rates_updated), updatedText(context, state.lastUpdatedMillis, state.nowMillis), icon = R.drawable.ic_updated)
                }
                Segment(1, 7) {
                    SettingRow(stringResource(R.string.last_checked), checkedText(state.info.lastCheckedAt, state.nowMillis), icon = R.drawable.ic_checked)
                }
                Segment(2, 7) {
                    SettingRow(stringResource(R.string.data_source), sourceText(state.info.source), icon = R.drawable.ic_source)
                }
                val syncing = state.syncState == SyncState.Syncing
                Segment(3, 7, onClick = {
                    if (!syncing) {
                        haptic(HapticEvent.Action)
                        actions.onRefresh()
                    }
                }) {
                    SettingRow(
                        stringResource(if (syncing) R.string.refreshing else R.string.refresh_now),
                        icon = R.drawable.ic_refresh
                    )
                }
                Segment(4, 7) {
                    ToggleRow(
                        label = stringResource(R.string.fetch_on_open),
                        hint = stringResource(R.string.fetch_on_open_hint),
                        icon = R.drawable.ic_fetch,
                        checked = settings.refreshOnOpen
                    ) {
                        haptic(HapticEvent.Toggle)
                        actions.onRefreshOnOpen(it)
                    }
                }
                Segment(5, 7) {
                    ToggleRow(
                        label = stringResource(R.string.background_refresh),
                        hint = stringResource(R.string.background_refresh_hint),
                        icon = R.drawable.ic_background,
                        checked = settings.backgroundRefresh
                    ) {
                        haptic(HapticEvent.Toggle)
                        actions.onBackgroundRefresh(it)
                    }
                }
                Segment(6, 7) {
                    ChoiceRow(
                        label = stringResource(R.string.stale_warning),
                        icon = R.drawable.ic_stale,
                        options = listOf(
                            stringResource(R.string.hours_1),
                            stringResource(R.string.hours_3),
                            stringResource(R.string.hours_6)
                        ),
                        selectedIndex = STALE_CHOICES.indexOf(settings.staleAfterHours).coerceAtLeast(0),
                        onSelect = {
                            haptic(HapticEvent.Select)
                            actions.onStaleHours(STALE_CHOICES[it])
                        }
                    )
                }
            }

            Section(stringResource(R.string.section_about)) {
                Segment(0, 6) {
                    SettingRow(stringResource(R.string.version), appVersion(context), icon = R.drawable.ic_version)
                }
                val links = listOf(
                    Triple(R.string.rates_provider, R.drawable.ic_provider, RATES_URL to stringResource(R.string.rates_provider_value)),
                    Triple(R.string.website, R.drawable.ic_website, WEBSITE_URL to "curency.pages.dev"),
                    Triple(R.string.source_code, R.drawable.ic_code, SOURCE_CODE_URL to "GitHub"),
                    Triple(R.string.license, R.drawable.ic_license, LICENSE_URL to "GPL-3.0"),
                    Triple(R.string.developer, R.drawable.ic_developer, DEVELOPER_URL to "Earendel")
                )
                links.forEachIndexed { index, (label, icon, link) ->
                    Segment(index + 1, 6, onClick = {
                        haptic(HapticEvent.Select)
                        openUrl(context, link.first)
                    }) {
                        SettingRow(stringResource(label), hint = link.second, icon = icon) {
                            Image(
                                painter = painterResource(R.drawable.ic_arrow_up_right),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                colorFilter = ColorFilter.tint(colors.text)
                            )
                        }
                    }
                }
            }
            AppText(
                text = stringResource(R.string.disclaimer),
                color = colors.secondaryText,
                fontSize = 12.sp,
                singleLine = false,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AppText(
            text = title,
            color = CurrencyTheme.colors.secondaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        content()
    }
}

@Composable
private fun Segment(
    index: Int,
    count: Int,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentShape(index, count))
            .background(CurrencyTheme.colors.key)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String? = null,
    hint: String? = null,
    icon: Int? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    val colors = CurrencyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(colors.text)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            AppText(text = label, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, singleLine = false)
            if (hint != null) {
                AppText(text = hint, color = colors.secondaryText, fontSize = 12.sp, singleLine = false)
            }
        }
        if (value != null) {
            AppText(text = value, color = colors.secondaryText, fontSize = 14.sp)
        }
        trailing()
    }
}

@Composable
private fun ToggleRow(
    label: String,
    hint: String,
    checked: Boolean,
    icon: Int? = null,
    onChange: (Boolean) -> Unit
) {
    SettingRow(
        label = label,
        hint = hint,
        icon = icon,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
    ) {
        NothingSwitch(checked)
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    icon: Int,
    onSelect: (Int) -> Unit
) {
    val colors = CurrencyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(colors.text)
            )
            AppText(text = label, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background, CircleShape)
                .padding(4.dp)
        ) {
            val segment = maxWidth / options.size
            val position by animateDpAsState(
                targetValue = segment * selectedIndex,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 350f),
                label = "pill"
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(position.roundToPx(), 0) }
                    .width(segment)
                    .height(36.dp)
                    .background(colors.text, CircleShape)
            )
            Row {
                options.forEachIndexed { index, option ->
                    val ink by animateColorAsState(
                        if (index == selectedIndex) colors.background else colors.secondaryText,
                        tween(220),
                        label = "ink"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .plainClickable(option) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        AppText(text = option, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun updatedText(context: Context, millis: Long?, now: Long): String {
    if (millis == null) return "---"
    val age = if (now > 0L) {
        DateUtils.getRelativeTimeSpanString(
            millis,
            now,
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    } else {
        ""
    }
    val clock = DateFormat.getTimeFormat(context).format(Date(millis))
    return if (age.isEmpty()) clock else "$age · $clock"
}

@Composable
private fun checkedText(millis: Long?, now: Long): String {
    if (millis == null) return stringResource(R.string.never)
    return DateUtils.getRelativeTimeSpanString(
        millis,
        maxOf(now, millis),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE
    ).toString()
}

@Composable
private fun sourceText(source: RatesSource?): String = stringResource(
    when (source) {
        RatesSource.LiveApi -> R.string.source_live
        RatesSource.GithubMirror -> R.string.source_mirror
        RatesSource.GithubApi -> R.string.source_github_api
        null -> R.string.source_cached
    }
)

private fun appVersion(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull() ?: ""

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
