package com.example.ui.screens

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.VoiceCallApp
import com.example.utils.PreferencesManager
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
    app: VoiceCallApp = VoiceCallApp.instance,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val pm = remember { app.preferencesManager }

    val roleLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) {
        // Result handled
    }

    var effectEnabled by remember { mutableStateOf(pm.isVoiceEffectEnabled) }
    var defaultPreset by remember { mutableStateOf(pm.defaultPreset) }
    var bootEnabled by remember { mutableStateOf(pm.isStartOnBootEnabled) }
    var sampleRate by remember { mutableStateOf(pm.sampleRate) }
    var bufferSize by remember { mutableStateOf(pm.bufferSize) }
    var gamerModeEnabled by remember { mutableStateOf(pm.gamerModeEnabled) }
    var gamerDndEnabled by remember { mutableStateOf(pm.gamerDndEnabled) }
    var overlayOpacity by remember { mutableStateOf(pm.overlayOpacity.toFloat()) }
    var overlaySize by remember { mutableStateOf(pm.overlaySizeScale.toFloat()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Title
        Text(
            text = "System Settings",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        // Section: Gamer Mode
        SettingsCard(title = "GAMER MODE") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gamer Mode", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Show floating popup instead of full screen during games", color = TextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
                    }
                    Switch(
                        checked = gamerModeEnabled,
                        onCheckedChange = {
                            gamerModeEnabled = it
                            pm.gamerModeEnabled = it
                            if (it) {
                                val serviceIntent = android.content.Intent(context, com.example.service.GamerModeService::class.java)
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                    context.startForegroundService(serviceIntent)
                                } else {
                                    context.startService(serviceIntent)
                                }
                            } else {
                                context.stopService(android.content.Intent(context, com.example.service.GamerModeService::class.java))
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = AccentTeal)
                    )
                }

                if (gamerModeEnabled) {
                    Divider(color = BorderColor)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Do Not Disturb", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Silence non-favourite calls while gaming", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = gamerDndEnabled,
                            onCheckedChange = {
                                gamerDndEnabled = it
                                pm.gamerDndEnabled = it
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = AccentTeal)
                        )
                    }
                    
                    Divider(color = BorderColor)
                    
                    if (!android.provider.Settings.canDrawOverlays(context)) {
                        Button(
                            onClick = {
                                val intent = android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Draw Overlays Permission")
                        }
                    }

                    // Simple check if usage access is granted, sometimes unreliable so button just navigates
                    Button(
                        onClick = {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Usage Access Permission")
                    }
                }
            }
        }

        // Section: System Level Integration
        SettingsCard(title = "SYSTEM INTEGRATION") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Default Dialer App", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Set application as the system default handling carrier calls", color = TextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
                    }
                    val isDefaultCallApp = remember { com.example.utils.PhoneAccountHelper(context).isDefaultDialer() }
                    if (isDefaultCallApp) {
                        Text("ACTIVE", color = AccentTeal, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                    } else {
                        Button(
                            onClick = {
                                val intent = com.example.utils.PhoneAccountHelper(context).promptToSetDefaultDialerIntent()
                                if (intent != null) {
                                    roleLauncher.launch(intent)
                                } else {
                                    Toast.makeText(context, "Already default dialer or cannot change.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(start = 8.dp).height(32.dp)
                        ) {
                            Text("SET DEFAULT", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section: Audio Profile Configuration
        SettingsCard(title = "AUDIO ENGINE DEFINITIONS") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Effect by default toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Modulation On by Default", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Apply voice distortion on active picks instantly", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = effectEnabled,
                        onCheckedChange = {
                            effectEnabled = it
                            pm.isVoiceEffectEnabled = it
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = AccentTeal)
                    )
                }

                Divider(color = BorderColor)

                // Boot Startup toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Startup On Device Boot", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Launch listener sync daemon upon startup", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = bootEnabled,
                        onCheckedChange = {
                            bootEnabled = it
                            pm.isStartOnBootEnabled = it
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = AccentTeal)
                    )
                }

                Divider(color = BorderColor)

                // Raw Buffer configuration selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Audio Buffer Size", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(256, 512, 1024).forEach { size ->
                            val sSelected = bufferSize == size
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sSelected) DeepPurple else CosmicBackground)
                                    .clickable {
                                        bufferSize = size
                                        pm.bufferSize = size
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("$size", color = if (sSelected) TextPrimary else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Visual Theme and Version Specs
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "VoiceCall Android v1.3.4 (Stable-Build)",
                fontSize = 11.sp,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Dual-Fallback DSP Voice Modulator",
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPurpleLight,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CosmicSurface),
            shape = RoundedCornerShape(12.dp),
            content = {
                Box(modifier = Modifier.padding(14.dp)) {
                    content()
                }
            }
        )
    }
}
