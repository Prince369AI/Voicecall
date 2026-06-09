package com.example.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VoiceCallApp
import com.example.model.Call
import com.example.model.VoicePreset
import com.example.service.CallService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class InCallViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VoiceCallApp
    private val callRepository = app.callRepository
    private val audioProcessor = app.audioProcessor

    private var callService: CallService? = null
    private var isBound = false

    val activeCall: StateFlow<Call?> = callRepository.activeCall

    private val _serviceDuration = MutableStateFlow(0)
    val callDuration: StateFlow<Int> = _serviceDuration.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _activePreset = MutableStateFlow("Normal")
    val activePreset: StateFlow<String> = _activePreset.asStateFlow()

    val rmsLevel: StateFlow<Float> = audioProcessor.rmsLevel

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as CallService.CallServiceBinder
            val boundService = binder.getService()
            callService = boundService
            isBound = true

            // Gather and mirror live flow values
            viewModelScope.launch {
                boundService.callDuration.collect { _serviceDuration.value = it }
            }
            viewModelScope.launch {
                boundService.isMuted.collect { _isMuted.value = it }
            }
            viewModelScope.launch {
                boundService.isSpeakerOn.collect { _isSpeakerOn.value = it }
            }
            Log.i("InCallViewModel", "InCallViewModel bound successfully to CallService.")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            callService = null
            isBound = false
        }
    }

    sealed class CallState {
        object DIALING : CallState()
        object RINGING : CallState()
        object ACTIVE : CallState()
        object HOLDING : CallState()
        data class ENDED(val reason: String) : CallState()
        object UNKNOWN : CallState()
    }

    private val _callState = MutableStateFlow<CallState>(CallState.UNKNOWN)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val broadcastReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.example.CALL_STATUS") {
                val status = intent.getStringExtra("status")
                val reason = intent.getStringExtra("reason") ?: "Unavailable"
                _callState.value = when (status) {
                    "DIALING" -> CallState.DIALING
                    "RINGING" -> CallState.RINGING
                    "ACTIVE" -> CallState.ACTIVE
                    "HOLDING" -> CallState.HOLDING
                    "DISCONNECTED" -> CallState.ENDED(reason)
                    else -> CallState.UNKNOWN
                }
            }
        }
    }

    init {
        bindService()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            app.registerReceiver(broadcastReceiver, android.content.IntentFilter("com.example.CALL_STATUS"), Context.RECEIVER_EXPORTED)
        } else {
            app.registerReceiver(broadcastReceiver, android.content.IntentFilter("com.example.CALL_STATUS"))
        }
    }

    private fun bindService() {
        val intent = Intent(app, CallService::class.java)
        app.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun toggleMute() {
        callService?.toggleMute()
    }

    fun toggleSpeaker() {
        val current = _isSpeakerOn.value
        if (current) {
            com.example.service.VoiceCallInCallService.instance?.setAudioRoute(android.telecom.CallAudioState.ROUTE_EARPIECE)
        } else {
            com.example.service.VoiceCallInCallService.instance?.setAudioRoute(android.telecom.CallAudioState.ROUTE_SPEAKER)
        }
        callService?.toggleSpeaker()
    }

    fun applyEffect(preset: VoicePreset) {
        _activePreset.value = preset.name
        audioProcessor.applyPreset(preset)
    }

    fun adjustPitch(pitch: Float) {
        audioProcessor.activePitch = pitch
    }

    fun adjustFormant(formant: Float) {
        audioProcessor.activeFormant = formant
    }

    fun adjustReverb(reverb: Float) {
        audioProcessor.activeReverb = reverb
    }

    fun adjustNoiseSuppression(noise: Float) {
        audioProcessor.activeNoise = noise
    }

    fun answerCall() {
        com.example.service.VoiceCallInCallService.activeTelecomCall?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY)
        viewModelScope.launch {
            val prefs = app.preferencesManager
            val presets = com.example.model.VoicePreset.defaultPresets()
            val defaultPreset = presets.find { it.name == prefs.defaultPreset } ?: presets[0]
            audioProcessor.startProcessing(defaultPreset)
            
            activeCall.value?.let { current ->
                val activeCallObj = current.copy(status = "ACTIVE")
                callRepository.setActiveCall(activeCallObj)
                
                // Spawn calling foreground notification service
                val startIntent = Intent(app, CallService::class.java).apply {
                    action = CallService.ACTION_START_CALL
                    putExtra(CallService.EXTRA_CALLER_NAME, current.callerId)
                    putExtra(CallService.EXTRA_CALL_TYPE, current.type)
                }
                app.startService(startIntent)
            }
        }
    }

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private var currentRecordingPath: String? = null

    fun toggleRecording() {
        val currentCall = activeCall.value
        val phoneNumber = currentCall?.callerId ?: currentCall?.calleeId ?: "Unknown"

        if (_isRecording.value) {
            currentRecordingPath = app.callRecorder.stopRecording()
            _isRecording.value = false
        } else {
            currentRecordingPath = app.callRecorder.startRecording(phoneNumber)
            _isRecording.value = currentRecordingPath != null
        }
    }

    fun declineOrHangup() {
        if (_isRecording.value) {
            currentRecordingPath = app.callRecorder.stopRecording()
            _isRecording.value = false
        }
        val mappedCall = com.example.service.VoiceCallInCallService.activeTelecomCall
        if (mappedCall != null) {
            if (mappedCall.state == android.telecom.Call.STATE_RINGING) {
                mappedCall.reject(false, null)
            } else {
                mappedCall.disconnect()
            }
        }
        viewModelScope.launch {
            activeCall.value?.let { current ->
                val finalCall = current.copy(
                    status = "ENDED",
                    endTime = System.currentTimeMillis(),
                    effectUsed = _activePreset.value,
                    recordingPath = currentRecordingPath
                )
                app.database.callDao().insert(finalCall)
            }
            callRepository.setActiveCall(null)
            
            val stopIntent = Intent(app, CallService::class.java).apply {
                action = CallService.ACTION_END_CALL
            }
            app.startService(stopIntent)
        }
    }

    override fun onCleared() {
        super.onCleared()
        app.unregisterReceiver(broadcastReceiver)
        if (isBound) {
            app.unbindService(serviceConnection)
            isBound = false
        }
    }
}
