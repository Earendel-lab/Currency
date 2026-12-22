package com.earendel.currency.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { System, Dark, Light }

enum class GroupingStyle { Device, International, Indian }

data class UserSettings(
    val from: String = DEFAULT_FROM,
    val to: String = DEFAULT_TO,
    val favorites: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.System,
    val hapticsEnabled: Boolean = true,
    val refreshOnOpen: Boolean = true,
    val backgroundRefresh: Boolean = true,
    val staleAfterHours: Int = DEFAULT_STALE_HOURS,
    val grouping: GroupingStyle = GroupingStyle.Device,
    val decimals: Int = DECIMALS_AUTO
) {
    companion object {
        const val DEFAULT_FROM = "usd"
        const val DEFAULT_TO = "sar"
        const val DEFAULT_STALE_HOURS = 3
        const val DECIMALS_AUTO = -1
    }
}

class SettingsStore(private val context: Context) {

    val settings: Flow<UserSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            UserSettings(
                from = prefs[FROM] ?: UserSettings.DEFAULT_FROM,
                to = prefs[TO] ?: UserSettings.DEFAULT_TO,
                favorites = prefs[FAVORITES] ?: emptySet(),
                themeMode = prefs[THEME].toEnum(ThemeMode.System),
                hapticsEnabled = prefs[HAPTICS] ?: true,
                refreshOnOpen = prefs[REFRESH_ON_OPEN] ?: true,
                backgroundRefresh = prefs[BACKGROUND_REFRESH] ?: true,
                staleAfterHours = prefs[STALE_HOURS] ?: UserSettings.DEFAULT_STALE_HOURS,
                grouping = prefs[GROUPING].toEnum(GroupingStyle.Device),
                decimals = prefs[DECIMALS] ?: UserSettings.DECIMALS_AUTO
            )
        }

    suspend fun setPair(from: String, to: String) {
        context.settingsDataStore.edit {
            it[FROM] = from
            it[TO] = to
        }
    }

    suspend fun setFavorites(favorites: Set<String>) {
        context.settingsDataStore.edit { it[FAVORITES] = favorites }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[THEME] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[HAPTICS] = enabled }
    }

    suspend fun setRefreshOnOpen(enabled: Boolean) {
        context.settingsDataStore.edit { it[REFRESH_ON_OPEN] = enabled }
    }

    suspend fun setBackgroundRefresh(enabled: Boolean) {
        context.settingsDataStore.edit { it[BACKGROUND_REFRESH] = enabled }
    }

    suspend fun setStaleAfterHours(hours: Int) {
        context.settingsDataStore.edit { it[STALE_HOURS] = hours }
    }

    suspend fun setGrouping(style: GroupingStyle) {
        context.settingsDataStore.edit { it[GROUPING] = style.name }
    }

    suspend fun setDecimals(decimals: Int) {
        context.settingsDataStore.edit { it[DECIMALS] = decimals }
    }

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private companion object {
        val FROM = stringPreferencesKey("from")
        val TO = stringPreferencesKey("to")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val THEME = stringPreferencesKey("theme_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val REFRESH_ON_OPEN = booleanPreferencesKey("refresh_on_open")
        val BACKGROUND_REFRESH = booleanPreferencesKey("background_refresh")
        val STALE_HOURS = intPreferencesKey("stale_after_hours")
        val GROUPING = stringPreferencesKey("grouping_style")
        val DECIMALS = intPreferencesKey("decimals")
    }
}
