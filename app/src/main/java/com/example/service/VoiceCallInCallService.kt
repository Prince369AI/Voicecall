package com.example.service

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService
import android.util.Log
import kotlinx.coroutines.launch
import com.example.MainActivity
import com.example.VoiceCallApp

class VoiceCallInCallService : InCallService() {
    companion object {
        private const val TAG = "VoiceCallInCall"
        var activeTelecomCall: Call? = null
        var instance: VoiceCallInCallService? = null
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            updateAppState(call)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details?) {
            super.onDetailsChanged(call, details)
            updateAppState(call)
        }
    }

    override fun onCallAdded(call: Call?) {
        super.onCallAdded(call)
        try {
            Log.i(TAG, "Carrier call registered in UI list state: $call")
            if (call == null) return

            activeTelecomCall = call
            call.registerCallback(callCallback)
            updateAppState(call)
            
            val prefs = com.example.utils.PreferencesManager(this)
            val gamerModeOn = prefs.gamerModeEnabled
            val gameActive = com.example.service.GamerModeService.isRunning &&
                com.example.utils.GameDetector.getInstance(this).isGameActive()
            val overlayPermission = android.provider.Settings.canDrawOverlays(this)

            val numberString = call.details?.handle?.schemeSpecificPart ?: "Unknown"

            if (call.state == Call.STATE_RINGING || call.details?.state == Call.STATE_RINGING) {
                val fullScreenIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                val fullScreenPendingIntent = android.app.PendingIntent.getActivity(
                    this, 0, fullScreenIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )

                val notification = androidx.core.app.NotificationCompat.Builder(this, "channel_incoming")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Incoming Call")
                    .setContentText(numberString)
                    .setPriority(androidx.core.app.NotificationCompat.PRIORITY_MAX)
                    .setCategory(androidx.core.app.NotificationCompat.CATEGORY_CALL)
                    .setFullScreenIntent(fullScreenPendingIntent, true)
                    .setOngoing(true)
                    .build()

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    startForeground(1234, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
                } else {
                    startForeground(1234, notification)
                }
            }

            if (gamerModeOn && gameActive) {
                if (prefs.gamerDndEnabled) {
                    val number = call.details?.handle?.schemeSpecificPart ?: ""
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        val contact = VoiceCallApp.instance.contactRepository.getContactByPhone(number)
                        val isFavorite = contact?.isVoiceCallUser ?: false // Approximation if isFavorite doesn't exist
                        if (contact == null || !isFavorite) {
                            call.reject(false, null)
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                android.widget.Toast.makeText(this@VoiceCallInCallService, "Call from $number silenced — Gaming DND active", android.widget.Toast.LENGTH_LONG).show()
                            }
                        } else {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                if (overlayPermission) {
                                    com.example.ui.overlay.FloatingCallOverlay.show(this@VoiceCallInCallService, call)
                                } else {
                                    startIncomingCallActivity()
                                }
                            }
                        }
                    }
                    return
                }
                if (overlayPermission) {
                    com.example.ui.overlay.FloatingCallOverlay.show(this, call)
                    return
                }
            }

            startIncomingCallActivity()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCallAdded", e)
        }
    }

    private fun startIncomingCallActivity() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(launchIntent)
    }

    private fun updateAppState(call: Call) {
        try {
            val state = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                call.details?.state ?: call.state
            } else {
                call.state
            }
            
            val stateString = when (state) {
                Call.STATE_RINGING -> "RINGING"
                Call.STATE_DIALING -> "RINGING"
                Call.STATE_ACTIVE -> "ACTIVE"
                Call.STATE_HOLDING -> "HELD"
                Call.STATE_DISCONNECTING -> "DISCONNECTING"
                Call.STATE_DISCONNECTED -> "DISCONNECTED"
                Call.STATE_CONNECTING -> "CONNECTING"
                Call.STATE_SELECT_PHONE_ACCOUNT -> "CONNECTING"
                else -> "UNKNOWN"
            }

            val number = call.details?.handle?.schemeSpecificPart ?: "Unknown"

            // Route system carrier state machine into app's repository flow
            val rep = VoiceCallApp.instance.callRepository
            val currentCall = rep.activeCall.value
            
            val flowCall = currentCall?.copy(status = stateString) ?: com.example.model.Call(
                callerId = if (state == Call.STATE_RINGING) number else "You",
                calleeId = if (state == Call.STATE_RINGING) "You" else number,
                type = "CARRIER",
                direction = if (state == Call.STATE_RINGING) "INCOMING" else "OUTGOING",
                status = stateString
            )
            rep.setActiveCall(flowCall)

            if (stateString == "ACTIVE") {
                val startIntent = Intent(this, CallService::class.java).apply {
                    action = CallService.ACTION_START_CALL
                    putExtra(CallService.EXTRA_CALLER_NAME, flowCall.callerId)
                    putExtra(CallService.EXTRA_CALL_TYPE, flowCall.type)
                }
                startService(startIntent)
                
                val prefs = VoiceCallApp.instance.preferencesManager
                val presets = com.example.model.VoicePreset.defaultPresets()
                val defaultPreset = presets.find { it.name == prefs.defaultPreset } ?: presets[0]
                VoiceCallApp.instance.audioProcessor.startProcessing(defaultPreset)
            } else if (stateString == "DISCONNECTED") {
                val stopIntent = Intent(this, CallService::class.java).apply {
                    action = CallService.ACTION_END_CALL
                }
                startService(stopIntent)
                VoiceCallApp.instance.audioProcessor.stopProcessing()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in updateAppState", e)
        }
    }

    override fun onCallRemoved(call: Call?) {
        super.onCallRemoved(call)
        Log.i(TAG, "Carrier call removed.")
        if (call != null) {
            call.unregisterCallback(callCallback)
        }
        if (activeTelecomCall == call) {
            activeTelecomCall = null
        }
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            stopForeground(android.app.Service.STOP_FOREGROUND_REMOVE)
        } else {
            stopForeground(true)
        }
        
        VoiceCallApp.instance.callRepository.setActiveCall(null)
        VoiceCallApp.instance.audioProcessor.stopProcessing()
    }
}
