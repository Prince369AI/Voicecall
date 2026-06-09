package com.example.utils

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("voicecall_prefs", Context.MODE_PRIVATE)

    var isVoiceEffectEnabled: Boolean
        get() = prefs.getBoolean("voice_effect_enabled", true)
        set(value) = prefs.edit().putBoolean("voice_effect_enabled", value).apply()

    var defaultPreset: String
        get() = prefs.getString("default_preset", "Normal") ?: "Normal"
        set(value) = prefs.edit().putString("default_preset", value).apply()

    var ringtoneUri: String
        get() = prefs.getString("ringtone_uri", "") ?: ""
        set(value) = prefs.edit().putString("ringtone_uri", value).apply()

    var isStartOnBootEnabled: Boolean
        get() = prefs.getBoolean("start_on_boot", true)
        set(value) = prefs.edit().putBoolean("start_on_boot", value).apply()

    var userId: String
        get() = prefs.getString("user_id", "user_${(100000..999999).random()}") ?: ""
        set(value) = prefs.edit().putString("user_id", value).apply()

    var userName: String
        get() = prefs.getString("user_name", "Me") ?: "Me"
        set(value) = prefs.edit().putString("user_name", value).apply()

    var isOnline: Boolean
        get() = prefs.getBoolean("is_online", true)
        set(value) = prefs.edit().putBoolean("is_online", value).apply()

    var sampleRate: Int
        get() = prefs.getInt("sample_rate", 48000)
        set(value) = prefs.edit().putInt("sample_rate", value).apply()

    var bufferSize: Int
        get() = prefs.getInt("buffer_size", 512)
        set(value) = prefs.edit().putInt("buffer_size", value).apply()

    var gamerModeEnabled: Boolean
        get() = prefs.getBoolean("gamer_mode_enabled", false)
        set(value) = prefs.edit().putBoolean("gamer_mode_enabled", value).apply()

    var gamerDndEnabled: Boolean
        get() = prefs.getBoolean("gamer_dnd", false)
        set(value) = prefs.edit().putBoolean("gamer_dnd", value).apply()

    var overlayPositionDefault: String
        get() = prefs.getString("overlay_position_default", "top_left") ?: "top_left"
        set(value) = prefs.edit().putString("overlay_position_default", value).apply()

    var overlayOpacity: Int
        get() = prefs.getInt("overlay_opacity", 92)
        set(value) = prefs.edit().putInt("overlay_opacity", value).apply()

    var overlaySizeScale: Int
        get() = prefs.getInt("overlay_size_scale", 100)
        set(value) = prefs.edit().putInt("overlay_size_scale", value).apply()

    var customGamePackages: Set<String>
        get() = prefs.getStringSet("custom_game_packages", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("custom_game_packages", value).apply()
}
