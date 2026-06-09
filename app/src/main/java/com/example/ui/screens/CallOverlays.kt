package com.example.ui.screens

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Call
import com.example.model.VoicePreset
import com.example.utils.SoundManager
import com.example.utils.ContactUtils
import com.example.viewmodel.InCallViewModel
import com.example.ui.theme.*
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun IncomingCallOverlay(
    viewModel: InCallViewModel,
    call: Call
) {
    val context = LocalContext.current
    val view = LocalView.current
    val soundManager = remember { SoundManager(context) }
    
    // Auto-terminate rings after 30 seconds (standard PSTN limits)
    DisposableEffect(Unit) {
        soundManager.startIncomingRingtone()
        val handler = Handler(Looper.getMainLooper())
        val timeoutRunnable = Runnable {
            viewModel.declineOrHangup()
            Toast.makeText(context, "Call Missed", Toast.LENGTH_SHORT).show()
        }
        handler.postDelayed(timeoutRunnable, 30000)

        onDispose {
            soundManager.stopIncomingRingtone()
            handler.removeCallbacks(timeoutRunnable)
        }
    }

    var swipeOffset by remember { mutableStateOf(0f) }

    // Pulsing animation for avatar
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CosmicBackground, Color.Black)))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxHeight()
        ) {
            // TOP caller identity card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 80.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(DeepPurple.copy(alpha = 0.2f))
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(DeepPurpleLight, DeepPurple))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ContactUtils.getInitials(call.callerId),
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = call.callerId,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(AccentTeal.copy(alpha = 0.15f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Hearing,
                        contentDescription = null,
                        tint = AccentTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "INCOMING CALL",
                        fontSize = 12.sp,
                        color = AccentTeal,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )
                }
            }

            // MIDDLE slider tutorial caption
            Text(
                text = "SWIPE TO RESPOND",
                color = TextSecondary.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )

            // BOTTOM swipe trigger rows
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .background(CosmicSurface.copy(alpha = 0.6f))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // Background visual hint arrows
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AccentRed.copy(alpha = 0.8f))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = AccentTeal.copy(alpha = 0.8f))
                }

                // Slider handles
                Box(
                    modifier = Modifier
                        .offset { IntOffset(swipeOffset.roundToInt(), 0) }
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (swipeOffset > 0) listOf(AccentTeal, DeepPurple) 
                                else if (swipeOffset < 0) listOf(AccentRed, Color.Red.copy(alpha=0.5f))
                                else listOf(DeepPurpleLight, DeepPurple)
                            )
                        )
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                swipeOffset = (swipeOffset + delta).coerceIn(-120f, 120f)
                            },
                            onDragStopped = {
                                if (swipeOffset > 90f) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    viewModel.answerCall()
                                } else if (swipeOffset < -90f) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    viewModel.declineOrHangup()
                                } else {
                                    swipeOffset = 0f
                                }
                            }
                        )
                        .testTag("incoming_swipe_handle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Phone, "Swipe Trigger", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun InCallOverlay(
    viewModel: InCallViewModel,
    call: Call
) {
    val context = LocalContext.current
    val view = LocalView.current
    val soundManager = remember { SoundManager(context) }

    val duration by viewModel.callDuration.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsState()
    val activePreset by viewModel.activePreset.collectAsState()
    val rawAmplitude by viewModel.rmsLevel.collectAsState()

    val callState by viewModel.callState.collectAsState()

    val toneGenerator = remember { android.media.ToneGenerator(android.media.AudioManager.STREAM_VOICE_CALL, 100) }
    
    LaunchedEffect(callState) {
        when (callState) {
            is InCallViewModel.CallState.DIALING -> {
                toneGenerator.startTone(android.media.ToneGenerator.TONE_SUP_DIAL)
            }
            is InCallViewModel.CallState.RINGING -> {
                toneGenerator.startTone(android.media.ToneGenerator.TONE_SUP_RINGTONE)
            }
            is InCallViewModel.CallState.ENDED -> {
                toneGenerator.stopTone()
                kotlinx.coroutines.delay(2000)
                com.example.VoiceCallApp.instance.callRepository.setActiveCall(null)
            }
            else -> {
                toneGenerator.stopTone()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { toneGenerator.release() }
    }

    // Slide up effect choices visible
    var showFullEffectsPane by remember { mutableStateOf(false) }

    // Retain a buffer of last 40 frames amplitude values to animate wave movements cleanly
    val waveBars = remember { mutableStateListOf<Float>().apply { repeat(40) { add(0f) } } }

    LaunchedEffect(rawAmplitude) {
        waveBars.add(rawAmplitude)
        if (waveBars.size > 40) {
            waveBars.removeAt(0)
        }
    }

    // Toggle speaker loop actions
    LaunchedEffect(isSpeakerOn) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        am.isSpeakerphoneOn = isSpeakerOn
    }

    // Loop ringback tone if call dialing
    DisposableEffect(call.status) {
        if (call.status == "RINGING" && call.direction == "OUTGOING") {
            soundManager.startOutgoingRingback()
        } else {
            soundManager.stopOutgoingRingback()
        }
        onDispose {
            soundManager.stopOutgoingRingback()
        }
    }

    // Keep screen on during calls
    val currentView = LocalView.current
    DisposableEffect(Unit) {
        currentView.keepScreenOn = true
        onDispose {
            currentView.keepScreenOn = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxHeight()
        ) {
            // TOP: Caller Credentials Box
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                // Avatar representation
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(DeepPurple.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ContactUtils.getInitials(call.calleeId),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurpleLight
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                
                Text(
                    text = if (call.direction == "OUTGOING") call.calleeId else call.callerId,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Ring status / timer ticker
                val connectionLabel = when (callState) {
                    is InCallViewModel.CallState.DIALING -> "Dialing..."
                    is InCallViewModel.CallState.RINGING -> "Calling..."
                    is InCallViewModel.CallState.ACTIVE -> {
                        val m = duration / 60
                        val s = duration % 60
                        String.format("%02d:%02d", m, s)
                    }
                    is InCallViewModel.CallState.HOLDING -> "On Hold"
                    is InCallViewModel.CallState.ENDED -> (callState as InCallViewModel.CallState.ENDED).reason
                    else -> "Connecting..."
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (call.status == "HELD") Color(0xFFFFB300).copy(alpha = 0.2f)
                                else AccentTeal.copy(alpha = 0.2f)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = call.type,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (call.status == "HELD") Color(0xFFFFB300) else AccentTeal
                        )
                    }

                    Text(
                        text = connectionLabel,
                        color = if (call.status == "HELD") Color(0xFFFFB300) else TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (activePreset != "Normal") {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepPurple)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Effect: $activePreset",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }

            // MIDDLE: Waveform Visualizer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clickable { showFullEffectsPane = !showFullEffectsPane },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barWidth = size.width / 40f
                    val brush = Brush.linearGradient(
                        colors = listOf(DeepPurple, AccentTeal),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f)
                    )

                    for (i in 0 until waveBars.size) {
                        val amp = waveBars[i]
                        // Standard amplitude calculation plus minimal random flicker to look organic
                        val rawHeight = amp * size.height * 0.9f
                        val height = if (call.status == "ACTIVE") rawHeight.coerceAtLeast(6f) else 4f
                        
                        val x = i * barWidth
                        val y = (size.height - height) / 2f
                        
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(x + (barWidth * 0.15f), y),
                            size = Size(barWidth * 0.7f, height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
                        )
                    }
                }
            }

            // BOTTOM Actions Control Console Panel
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // ROW 1: System settings calls: Mute / Speaker / Hold / Record
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Mute
                    InCallActionButton(
                        icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = "Mute",
                        activeColor = AccentRed,
                        isActive = isMuted,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.toggleMute()
                        }
                    )

                    // Speaker
                    InCallActionButton(
                        icon = if (isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                        label = "Speaker",
                        activeColor = AccentTeal,
                        isActive = isSpeakerOn,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.toggleSpeaker()
                        }
                    )
                    
                    val isRecording by viewModel.isRecording.collectAsState()

                    // Record
                    InCallActionButton(
                        icon = Icons.Default.FiberManualRecord,
                        label = "Record",
                        activeColor = AccentRed,
                        isActive = isRecording,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.toggleRecording()
                        }
                    )

                    // Hold / Swap
                    InCallActionButton(
                        icon = Icons.Default.Pause,
                        label = "Hold",
                        activeColor = Color(0xFFFFB300),
                        isActive = call.status == "HELD",
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            // Simulate switching database active calls
                            val rep = com.example.VoiceCallApp.instance.callRepository
                            val currentActive = rep.activeCall.value
                            if (currentActive != null) {
                                val nextStatus = if (currentActive.status == "HELD") "ACTIVE" else "HELD"
                                rep.setActiveCall(currentActive.copy(status = nextStatus))
                            }
                        }
                    )
                }

                // ROW 2: Horizontal effects fast picker panel
                HorizontalEffectsChipRow(
                    activePreset = activePreset,
                    onPresetSelected = { preset ->
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        viewModel.applyEffect(preset)
                    }
                )

                // ROW 3: Large Red Hangup Button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(AccentRed)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            viewModel.declineOrHangup()
                        }
                        .testTag("hangup_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Hangup",
                        tint = TextPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HorizontalEffectsChipRow(
    activePreset: String,
    onPresetSelected: (VoicePreset) -> Unit
) {
    Column {
        Text(
            text = "TAP TO INSTANTLY CHANGE DSP EFFECT",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPurpleLight,
            modifier = Modifier.padding(bottom = 6.dp).align(Alignment.CenterHorizontally)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            val list = VoicePreset.defaultPresets()
            items(list) { preset ->
                val selected = activePreset == preset.name
                val color = if (selected) DeepPurple else CosmicSurface
                val txtColor = if (selected) TextPrimary else TextSecondary
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(color)
                        .clickable { onPresetSelected(preset) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.name,
                        color = txtColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun InCallActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    activeColor: Color,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (isActive) activeColor else CosmicSurface)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) CosmicBackground else TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (isActive) activeColor else TextSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}
