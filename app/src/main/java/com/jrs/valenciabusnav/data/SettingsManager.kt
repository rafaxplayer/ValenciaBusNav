package com.jrs.valenciabusnav.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {

    companion object {
        private val KEY_NIGHT_MODE = booleanPreferencesKey("night_mode")
        private val KEY_STOP_SOUND = booleanPreferencesKey("stop_sound")
        private val KEY_SHOW_LINE_INFO = booleanPreferencesKey("show_line_info")
        private val KEY_OUTBOUND_COLOR = intPreferencesKey("outbound_color")
        private val KEY_INBOUND_COLOR = intPreferencesKey("inbound_color")
        private val KEY_STOP_SIZE = floatPreferencesKey("stop_size")
        private val KEY_LINE_WIDTH = floatPreferencesKey("line_width")
        private val KEY_SHOW_ARROWS = booleanPreferencesKey("show_arrows")
        private val KEY_SHOW_NEXT_STOP_DET = booleanPreferencesKey("show_next_stop_detail")
        private val KEY_GTFS_LAST_MODIFIED = stringPreferencesKey("gtfs_last_modified")
        private val KEY_HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
    }

    val hasSeenOnboardingFlow: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_HAS_SEEN_ONBOARDING] ?: false }

    val nightModeFlow: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_NIGHT_MODE] ?: false }
    val stopSoundFlow: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_STOP_SOUND] ?: true }
    val showLineInfoFlow: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_SHOW_LINE_INFO] ?: true }
    val outboundColorFlow: Flow<Int> =
        context.settingsDataStore.data.map { it[KEY_OUTBOUND_COLOR] ?: Color(0xFF6200EE).toArgb() }
    val inboundColorFlow: Flow<Int> =
        context.settingsDataStore.data.map { it[KEY_INBOUND_COLOR] ?: Color(0xFFE91E63).toArgb() }
    val stopSizeFlow: Flow<Float> = context.settingsDataStore.data.map { it[KEY_STOP_SIZE] ?: 24f }
    val lineWidthFlow: Flow<Float> =
        context.settingsDataStore.data.map { it[KEY_LINE_WIDTH] ?: 15f }
    val showArrowsFlow: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_SHOW_ARROWS] ?: true }
    val showNextStopDetailFlow: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_SHOW_NEXT_STOP_DET] ?: false }

    suspend fun setNightMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_NIGHT_MODE] = enabled }
    }

    suspend fun setStopSound(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_STOP_SOUND] = enabled }
    }

    suspend fun setShowLineInfo(show: Boolean) {
        context.settingsDataStore.edit { it[KEY_SHOW_LINE_INFO] = show }
    }

    suspend fun setOutboundColor(color: Int) {
        context.settingsDataStore.edit { it[KEY_OUTBOUND_COLOR] = color }
    }

    suspend fun setInboundColor(color: Int) {
        context.settingsDataStore.edit { it[KEY_INBOUND_COLOR] = color }
    }

    suspend fun setStopSize(size: Float) {
        context.settingsDataStore.edit { it[KEY_STOP_SIZE] = size }
    }

    suspend fun setLineWidth(width: Float) {
        context.settingsDataStore.edit { it[KEY_LINE_WIDTH] = width }
    }

    suspend fun setShowArrows(show: Boolean) {
        context.settingsDataStore.edit { it[KEY_SHOW_ARROWS] = show }
    }

    suspend fun setShowNextStopDetail(show: Boolean) {
        context.settingsDataStore.edit { it[KEY_SHOW_NEXT_STOP_DET] = show }
    }

    suspend fun resetSettings() {
        context.settingsDataStore.edit { it.clear() }
    }

    suspend fun getGtfsLastModified(): String? {
        return context.settingsDataStore.data.first()[KEY_GTFS_LAST_MODIFIED]
    }

    suspend fun setGtfsLastModified(lastModified: String) {
        context.settingsDataStore.edit { it[KEY_GTFS_LAST_MODIFIED] = lastModified }
    }

    suspend fun setHasSeenOnboarding(seen: Boolean) {
        context.settingsDataStore.edit { it[KEY_HAS_SEEN_ONBOARDING] = seen }
    }
}
