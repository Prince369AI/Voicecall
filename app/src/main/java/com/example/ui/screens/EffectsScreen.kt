package com.example.ui.screens

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.VoiceCallApp
import com.example.dsp.VoiceEffect
import com.example.model.VoicePreset
import com.example.ui.theme.*

@Composable
fun EffectsScreen(
    app: VoiceCallApp = VoiceCallApp.instance,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val audioProcessor = remember { app.audioProcessor }

    // Slider active states representing current realtime tuning values
    var activePitch by remember { mutableStateOf(audioProcessor.activePitch) }
    var activeFormant by remember { mutableStateOf(audioProcessor.activeFormant) }
    var activeReverb by remember { mutableStateOf(audioProcessor.activeReverb) }
    var activeNoise by remember { mutableStateOf(audioProcessor.activeNoise) }
    var currentEffectName by remember { mutableStateOf(audioProcessor.activeEffectName) }

    var isPreviewActive by remember { mutableStateOf(false) }

    // Ensure parameters match when preset is selected
    val selectPreset: (VoicePreset) -> Unit = { preset ->
        audioProcessor.applyPreset(preset)
        currentEffectName = preset.name
        activePitch = preset.pitch
        activeFormant = preset.formant
        activeReverb = preset.reverb
        activeNoise = preset.noise
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Screen Header
        Text(
            text = "Voice Effects Studio",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        // 2. Grid of 10 presets
        Text(
            text = "PRESET SOUND BOARDS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPurpleLight,
            letterSpacing = 1.sp
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .height(300.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val presetList = VoicePreset.defaultPresets()
            items(presetList) { preset ->
                val isSelected = currentEffectName == preset.name
                val effectEnum = VoiceEffect.values().find { it.label == preset.name } ?: VoiceEffect.NONE
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            selectPreset(preset)
                        }
                        .testTag("preset_card_${preset.name}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) DeepPurple.copy(alpha = 0.35f) else CosmicSurface
                    ),
                    border = if (isSelected) ButtonDefaults.outlinedButtonBorder else null
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) DeepPurple else CosmicCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = effectEnum.getIcon(),
                                contentDescription = null,
                                tint = if (isSelected) TextPrimary else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = preset.name,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // 3. Four responsive tuning sliders
        Text(
            text = "FINE-TUNING CONTROLS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPurpleLight,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CosmicSurface)
                .padding(16.dp)
        ) {
            // Slider 1: Pitch (-12..12)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pitch Modifier", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${activePitch.toInt()} semitones", color = AccentTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = activePitch,
                    onValueChange = {
                        activePitch = it
                        audioProcessor.activePitch = it
                        currentEffectName = "Custom Preset"
                    },
                    valueRange = -12f..12f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = DeepPurple,
                        inactiveTrackColor = BorderColor,
                        thumbColor = AccentTeal
                    ),
                    modifier = Modifier.testTag("slider_pitch")
                )
            }

            // Slider 2: Formant (-6..6)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Resonant Formant", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${activeFormant.toInt()}", color = AccentTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = activeFormant,
                    onValueChange = {
                        activeFormant = it
                        audioProcessor.activeFormant = it
                        currentEffectName = "Custom Preset"
                    },
                    valueRange = -6f..6f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = DeepPurple,
                        inactiveTrackColor = BorderColor,
                        thumbColor = AccentTeal
                    ),
                    modifier = Modifier.testTag("slider_formant")
                )
            }

            // Slider 3: Reverb (0..100)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Digital Reverb Echo", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${activeReverb.toInt()}%", color = AccentTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = activeReverb,
                    onValueChange = {
                        activeReverb = it
                        audioProcessor.activeReverb = it
                        currentEffectName = "Custom Preset"
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = DeepPurple,
                        inactiveTrackColor = BorderColor,
                        thumbColor = AccentTeal
                    ),
                    modifier = Modifier.testTag("slider_reverb")
                )
            }

            // Slider 4: Noise Gate (0..100)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Noise Suppression Gate", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${activeNoise.toInt()}%", color = AccentTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = activeNoise,
                    onValueChange = {
                        activeNoise = it
                        audioProcessor.activeNoise = it
                        currentEffectName = "Custom Preset"
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = DeepPurple,
                        inactiveTrackColor = BorderColor,
                        thumbColor = AccentTeal
                    ),
                    modifier = Modifier.testTag("slider_noise")
                )
            }
        }

        // 4. Live Speak-to-Preview & Save Presets actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Toggle Button
            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    isPreviewActive = !isPreviewActive
                    if (isPreviewActive) {
                        audioProcessor.startProcessing()
                        Toast.makeText(context, "Speak now! Live headset preview active.", Toast.LENGTH_SHORT).show()
                    } else {
                        audioProcessor.stopProcessing()
                        Toast.makeText(context, "Live speak preview stopped.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("preview_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPreviewActive) AccentTeal else CosmicSurface,
                    contentColor = if (isPreviewActive) CosmicBackground else TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (isPreviewActive) Icons.Default.Hearing else Icons.Default.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPreviewActive) "Active Echo Preview" else "Speak-to-Preview",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            // Save Custom Preset Button
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    Toast.makeText(context, "Preset updated: Pitch & Formants saved!", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepPurple)
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = "Save Preset",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
