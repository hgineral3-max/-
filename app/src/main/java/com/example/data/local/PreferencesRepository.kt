package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CountingMode
import com.example.data.model.DateKeyUtil
import com.example.data.model.TasbihSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tasbihDataStore: DataStore<Preferences> by preferencesDataStore(name = "tasbih_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_DHIKR_ID = intPreferencesKey("active_dhikr_id")
        val COUNTING_MODE = stringPreferencesKey("counting_mode")
        val TICK_SOUND = booleanPreferencesKey("tick_sound_enabled")
        val MILESTONE_SOUND = booleanPreferencesKey("milestone_sound_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val VOLUME_KEY_CONTROL = booleanPreferencesKey("volume_key_control")
        val AUTO_SHOW_BUBBLE = booleanPreferencesKey("auto_show_bubble")
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled_v2")
        val TICK_VOLUME = floatPreferencesKey("tick_volume")
        val MILESTONE_VOLUME = floatPreferencesKey("milestone_volume")
        val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
    }

    val settingsFlow: Flow<TasbihSettings> = context.tasbihDataStore.data.map { prefs ->
        val modeName = prefs[Keys.COUNTING_MODE] ?: CountingMode.AUTO.name
        val mode = runCatching { CountingMode.valueOf(modeName) }.getOrDefault(CountingMode.AUTO)
        TasbihSettings(
            activeDhikrId = prefs[Keys.ACTIVE_DHIKR_ID] ?: 1,
            countingMode = mode,
            tickSoundEnabled = prefs[Keys.TICK_SOUND] ?: true,
            milestoneSoundEnabled = prefs[Keys.MILESTONE_SOUND] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            volumeKeyControlEnabled = prefs[Keys.VOLUME_KEY_CONTROL] ?: true,
            autoShowBubble = prefs[Keys.AUTO_SHOW_BUBBLE] ?: true,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
            tickVolume = prefs[Keys.TICK_VOLUME] ?: 0.65f,
            milestoneVolume = prefs[Keys.MILESTONE_VOLUME] ?: 1.0f
        )
    }

    suspend fun getSettingsOnce(): TasbihSettings = settingsFlow.first()

    suspend fun setActiveDhikrId(id: Int) {
        context.tasbihDataStore.edit { it[Keys.ACTIVE_DHIKR_ID] = id }
    }

    suspend fun setCountingMode(mode: CountingMode) {
        context.tasbihDataStore.edit { it[Keys.COUNTING_MODE] = mode.name }
    }

    suspend fun setTickSoundEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { it[Keys.TICK_SOUND] = enabled }
    }

    suspend fun setMilestoneSoundEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { it[Keys.MILESTONE_SOUND] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setVolumeKeyControlEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { it[Keys.VOLUME_KEY_CONTROL] = enabled }
    }

    suspend fun setAutoShowBubble(enabled: Boolean) {
        context.tasbihDataStore.edit { it[Keys.AUTO_SHOW_BUBBLE] = enabled }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setTickVolume(volume: Float) {
        context.tasbihDataStore.edit { it[Keys.TICK_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMilestoneVolume(volume: Float) {
        context.tasbihDataStore.edit { it[Keys.MILESTONE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun checkAndUpdateDayRollover(): Boolean {
        val today = DateKeyUtil.today()
        var rolledOver = false
        context.tasbihDataStore.edit { prefs ->
            val last = prefs[Keys.LAST_ACTIVE_DATE]
            if (last != null && last != today) {
                rolledOver = true
            }
            prefs[Keys.LAST_ACTIVE_DATE] = today
        }
        return rolledOver
    }
}
