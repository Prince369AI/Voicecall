package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "presets")
data class VoicePreset(
    @PrimaryKey val name: String,
    val pitch: Float, // -12..12
    val formant: Float, // -6..6
    val reverb: Float, // 0..100
    val noise: Float, // 0..100
    val isCustom: Boolean = false
) {
    companion object {
        fun defaultPresets(): List<VoicePreset> = listOf(
            VoicePreset("Normal", 0.0f, 0.0f, 0.0f, 10.0f, false),
            VoicePreset("Robot", -3.0f, -4.0f, 40.0f, 30.0f, false),
            VoicePreset("Deep", -6.0f, -3.0f, 20.0f, 5.0f, false),
            VoicePreset("Chipmunk", 8.0f, 4.0f, 10.0f, 15.0f, false),
            VoicePreset("Female", 4.0f, 2.0f, 15.0f, 10.0f, false),
            VoicePreset("Male", -4.0f, -2.0f, 15.0f, 10.0f, false),
            VoicePreset("Cave", 0.0f, -1.0f, 90.0f, 25.0f, false),
            VoicePreset("Alien", 6.0f, -5.0f, 80.0f, 40.0f, false),
            VoicePreset("Radio", 2.0f, 3.0f, 5.0f, 75.0f, false),
            VoicePreset("Monster", -8.0f, -5.0f, 50.0f, 20.0f, false)
        )
    }
}
