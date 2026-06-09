package com.example.dsp

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class VoiceEffect(
    val label: String,
    val defaultPitch: Float,
    val defaultFormant: Float,
    val defaultReverb: Float,
    val defaultNoise: Float
) {
    NONE("Normal", 0.0f, 0.0f, 0.0f, 10.0f),
    ROBOT("Robot", -3.0f, -4.0f, 40.0f, 30.0f),
    DEEP("Deep", -6.0f, -3.0f, 20.0f, 5.0f),
    CHIPMUNK("Chipmunk", 8.0f, 4.0f, 10.0f, 15.0f),
    FEMALE("Female", 4.0f, 2.0f, 15.0f, 10.0f),
    MALE("Male", -4.0f, -2.0f, 15.0f, 10.0f),
    CAVE("Cave", 0.0f, -1.0f, 90.0f, 25.0f),
    ALIEN("Alien", 6.0f, -5.0f, 80.0f, 40.0f),
    RADIO("Radio", 2.0f, 3.0f, 5.0f, 75.0f),
    MONSTER("Monster", -8.0f, -5.0f, 50.0f, 20.0f);

    fun getIcon(): ImageVector {
        return when (this) {
            NONE -> Icons.Default.Hearing
            ROBOT -> Icons.Default.SmartToy
            DEEP -> Icons.Default.MusicNote
            CHIPMUNK -> Icons.Default.ChildCare
            FEMALE -> Icons.Default.Face
            MALE -> Icons.Default.FaceRetouchingNatural
            CAVE -> Icons.Default.Landscape
            ALIEN -> Icons.Default.Psychology
            RADIO -> Icons.Default.Radio
            MONSTER -> Icons.Default.BugReport
        }
    }
}
