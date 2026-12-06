package com.kestriel.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("kestriel_settings")

data class AppSettings(
    val theme: String = "dark",
    val cobaltUrl: String = "",
    val cobaltKey: String = "",
    val destination: String = "library",
    val sortKey: String = "added",
    val sortDir: String = "desc",
    val filter: String = "all",
    val volume: Float = 1f,
    val muted: Boolean = false,
    val rate: Float = 1f,
    val repeat: String = "off",
    val shuffle: Boolean = false,
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val cobaltUrl = stringPreferencesKey("cobalt_url")
        val cobaltKey = stringPreferencesKey("cobalt_key")
        val destination = stringPreferencesKey("destination")
        val sortKey = stringPreferencesKey("sort_key")
        val sortDir = stringPreferencesKey("sort_dir")
        val filter = stringPreferencesKey("filter")
        val volume = floatPreferencesKey("volume")
        val muted = booleanPreferencesKey("muted")
        val rate = floatPreferencesKey("rate")
        val repeat = stringPreferencesKey("repeat")
        val shuffle = booleanPreferencesKey("shuffle")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            theme = p[Keys.theme] ?: "dark",
            cobaltUrl = p[Keys.cobaltUrl] ?: "",
            cobaltKey = p[Keys.cobaltKey] ?: "",
            destination = p[Keys.destination] ?: "library",
            sortKey = p[Keys.sortKey] ?: "added",
            sortDir = p[Keys.sortDir] ?: "desc",
            filter = p[Keys.filter] ?: "all",
            volume = p[Keys.volume] ?: 1f,
            muted = p[Keys.muted] ?: false,
            rate = p[Keys.rate] ?: 1f,
            repeat = p[Keys.repeat] ?: "off",
            shuffle = p[Keys.shuffle] ?: false,
        )
    }

    suspend fun patch(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = AppSettings(
                theme = prefs[Keys.theme] ?: "dark",
                cobaltUrl = prefs[Keys.cobaltUrl] ?: "",
                cobaltKey = prefs[Keys.cobaltKey] ?: "",
                destination = prefs[Keys.destination] ?: "library",
                sortKey = prefs[Keys.sortKey] ?: "added",
                sortDir = prefs[Keys.sortDir] ?: "desc",
                filter = prefs[Keys.filter] ?: "all",
                volume = prefs[Keys.volume] ?: 1f,
                muted = prefs[Keys.muted] ?: false,
                rate = prefs[Keys.rate] ?: 1f,
                repeat = prefs[Keys.repeat] ?: "off",
                shuffle = prefs[Keys.shuffle] ?: false,
            )
            val next = transform(current)
            prefs[Keys.theme] = next.theme
            prefs[Keys.cobaltUrl] = next.cobaltUrl
            prefs[Keys.cobaltKey] = next.cobaltKey
            prefs[Keys.destination] = next.destination
            prefs[Keys.sortKey] = next.sortKey
            prefs[Keys.sortDir] = next.sortDir
            prefs[Keys.filter] = next.filter
            prefs[Keys.volume] = next.volume
            prefs[Keys.muted] = next.muted
            prefs[Keys.rate] = next.rate
            prefs[Keys.repeat] = next.repeat
            prefs[Keys.shuffle] = next.shuffle
        }
    }
}
