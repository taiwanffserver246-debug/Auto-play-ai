package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.axionPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "axion_settings"
)

data class AxionSettings(
    val defaultSpeed: Float = 1.0f,
    val defaultTranspose: Int = 0,
    val noteDurationMs: Int = 140,
    val chordArpeggioGapMs: Int = 0,
    val floatingOpacity: Float = 0.94f,
    val floatingCompactMode: Boolean = false,
    val autoStopOnRobloxClose: Boolean = true,
    val audioPreviewEnabled: Boolean = true,
    val offlineOnlyMode: Boolean = false,
    val robloxPackageName: String = "com.roblox.client",
    val activeSheetId: Long = 0L
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DEFAULT_TRANSPOSE = intPreferencesKey("default_transpose")
        val NOTE_DURATION_MS = intPreferencesKey("note_duration_ms")
        val CHORD_ARPEGGIO_GAP_MS = intPreferencesKey("chord_arpeggio_gap_ms")
        val FLOATING_OPACITY = floatPreferencesKey("floating_opacity")
        val FLOATING_COMPACT_MODE = booleanPreferencesKey("floating_compact_mode")
        val AUTO_STOP_ROBLOX = booleanPreferencesKey("auto_stop_roblox")
        val AUDIO_PREVIEW = booleanPreferencesKey("audio_preview")
        val OFFLINE_ONLY_MODE = booleanPreferencesKey("offline_only_mode")
        val ROBLOX_PACKAGE = stringPreferencesKey("roblox_package")
        val ACTIVE_SHEET_ID = longPreferencesKey("active_sheet_id")
    }

    val settingsFlow: Flow<AxionSettings> = context.axionPrefsDataStore.data.map { prefs ->
        AxionSettings(
            defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            defaultTranspose = (prefs[Keys.DEFAULT_TRANSPOSE] ?: 0).coerceIn(-12, 12),
            noteDurationMs = (prefs[Keys.NOTE_DURATION_MS] ?: 140).coerceIn(40, 400),
            chordArpeggioGapMs = (prefs[Keys.CHORD_ARPEGGIO_GAP_MS] ?: 0).coerceIn(0, 25),
            floatingOpacity = (prefs[Keys.FLOATING_OPACITY] ?: 0.94f).coerceIn(0.55f, 1.0f),
            floatingCompactMode = prefs[Keys.FLOATING_COMPACT_MODE] ?: false,
            autoStopOnRobloxClose = prefs[Keys.AUTO_STOP_ROBLOX] ?: true,
            audioPreviewEnabled = prefs[Keys.AUDIO_PREVIEW] ?: true,
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY_MODE] ?: false,
            robloxPackageName = prefs[Keys.ROBLOX_PACKAGE] ?: "com.roblox.client",
            activeSheetId = prefs[Keys.ACTIVE_SHEET_ID] ?: 0L
        )
    }

    suspend fun updateSpeed(speed: Float) {
        context.axionPrefsDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateTranspose(semitones: Int) {
        context.axionPrefsDataStore.edit { it[Keys.DEFAULT_TRANSPOSE] = semitones.coerceIn(-12, 12) }
    }

    suspend fun updateNoteDuration(ms: Int) {
        context.axionPrefsDataStore.edit { it[Keys.NOTE_DURATION_MS] = ms.coerceIn(40, 400) }
    }

    suspend fun updateArpeggioGap(ms: Int) {
        context.axionPrefsDataStore.edit { it[Keys.CHORD_ARPEGGIO_GAP_MS] = ms.coerceIn(0, 25) }
    }

    suspend fun updateFloatingOpacity(opacity: Float) {
        context.axionPrefsDataStore.edit { it[Keys.FLOATING_OPACITY] = opacity.coerceIn(0.55f, 1.0f) }
    }

    suspend fun updateFloatingCompactMode(compact: Boolean) {
        context.axionPrefsDataStore.edit { it[Keys.FLOATING_COMPACT_MODE] = compact }
    }

    suspend fun updateAutoStopOnRobloxClose(enabled: Boolean) {
        context.axionPrefsDataStore.edit { it[Keys.AUTO_STOP_ROBLOX] = enabled }
    }

    suspend fun updateAudioPreviewEnabled(enabled: Boolean) {
        context.axionPrefsDataStore.edit { it[Keys.AUDIO_PREVIEW] = enabled }
    }

    suspend fun updateOfflineOnlyMode(enabled: Boolean) {
        context.axionPrefsDataStore.edit { it[Keys.OFFLINE_ONLY_MODE] = enabled }
    }

    suspend fun updateRobloxPackageName(pkg: String) {
        val clean = pkg.trim().ifEmpty { "com.roblox.client" }
        context.axionPrefsDataStore.edit { it[Keys.ROBLOX_PACKAGE] = clean }
    }

    suspend fun updateActiveSheetId(id: Long) {
        context.axionPrefsDataStore.edit { it[Keys.ACTIVE_SHEET_ID] = id }
    }
}
