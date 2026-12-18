package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AmbientMotionStyle
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsewave_prefs")

class ThemePreferencesStore(private val context: Context) {
    private object Keys {
        val PRESET_ID = stringPreferencesKey("preset_id")
        val CUSTOM_PRIMARY = longPreferencesKey("custom_primary")
        val CUSTOM_SECONDARY = longPreferencesKey("custom_secondary")
        val MOTION_STYLE = stringPreferencesKey("motion_style")
        val BG_PHOTO_URI = stringPreferencesKey("bg_photo_uri")
        val BACKDROP_DIMMING = floatPreferencesKey("backdrop_dimming")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
    }

    val preferencesFlow: Flow<ThemePreferences> = context.themeDataStore.data.map { prefs ->
        val motionName = prefs[Keys.MOTION_STYLE] ?: AmbientMotionStyle.AURORA_WAVES.name
        val motion = runCatching { AmbientMotionStyle.valueOf(motionName) }
            .getOrDefault(AmbientMotionStyle.AURORA_WAVES)
        ThemePreferences(
            presetId = prefs[Keys.PRESET_ID] ?: "obsidian_neon",
            customPrimaryHex = prefs[Keys.CUSTOM_PRIMARY],
            customSecondaryHex = prefs[Keys.CUSTOM_SECONDARY],
            motionStyle = motion,
            backgroundPhotoUri = prefs[Keys.BG_PHOTO_URI]?.takeIf { it.isNotBlank() },
            backdropDimming = (prefs[Keys.BACKDROP_DIMMING] ?: 0.62f).coerceIn(0.25f, 0.90f),
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY] ?: false,
        )
    }

    suspend fun setPreset(presetId: String) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = presetId
            prefs.remove(Keys.CUSTOM_PRIMARY)
            prefs.remove(Keys.CUSTOM_SECONDARY)
        }
    }

    suspend fun setCustomPrimary(argb: Long?) {
        context.themeDataStore.edit { prefs ->
            if (argb == null) prefs.remove(Keys.CUSTOM_PRIMARY) else prefs[Keys.CUSTOM_PRIMARY] = argb
        }
    }

    suspend fun setCustomSecondary(argb: Long?) {
        context.themeDataStore.edit { prefs ->
            if (argb == null) prefs.remove(Keys.CUSTOM_SECONDARY) else prefs[Keys.CUSTOM_SECONDARY] = argb
        }
    }

    suspend fun setMotionStyle(style: AmbientMotionStyle) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.MOTION_STYLE] = style.name
        }
    }

    suspend fun setBackgroundPhotoUri(uri: String?) {
        context.themeDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.BG_PHOTO_URI) else prefs[Keys.BG_PHOTO_URI] = uri
        }
    }

    suspend fun setBackdropDimming(dimming: Float) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.BACKDROP_DIMMING] = dimming.coerceIn(0.25f, 0.90f)
        }
    }

    suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_ONLY] = enabled
        }
    }
}
