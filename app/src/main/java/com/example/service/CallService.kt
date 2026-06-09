package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.VoiceCallApp
import com.example.model.Call
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CallService : Service() {
    companion object {
        private const val TAG = "CallService"
        private const val NOTIFICATION_ID = 404
        
        const val ACTION_START_CALL = "com.example.action.START_CALL"
        const val ACTION_END_CALL = "com.example.action.END_CALL"
        const val ACTION_TOGGLE_MUTE = "com.example.action.TOGGLE_MUTE"
        
        const val EXTRA_CALLER_NAME = "com.example.extra.CALLER_NAME"
        const val EXTRA_CALL_TYPE = "com.example.extra.CALL_TYPE"
    }

    private val binder = CallServiceBinder()
    private val scope = CoroutineScope(Dispatchers.Default)
    private var timerJob: Job? = null

    private val _callDuration = MutableStateFlow(0)
    val callDuration: StateFlow<Int> = _callDuration.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    inner class CallServiceBinder : Binder() {
        fun getService(): CallService = this@CallService
    }

    override fun onBind(intent: Intent?): IBinder {
        Log.d(TAG, "onBind triggered")
        return binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_STICKY
        Log.i(TAG, "onStartCommand action: $action")

        when (action) {
            ACTION_START_CALL -> {
                val name = intent.getStringExtra(EXTRA_CALLER_NAME) ?: "Unknown"
                val type = intent.getStringExtra(EXTRA_CALL_TYPE) ?: "CARRIER"
                startCallSession(name, type)
            }
            ACTION_END_CALL -> {
                endCallSession()
            }
            ACTION_TOGGLE_MUTE -> {
                toggleMute()
            }
        }
        return START_STICKY
    }

    private fun startCallSession(callerName: String, callType: String) {
        Log.i(TAG, "Starting calling background session for $callerName ($callType)")
        
        // Ensure DSP Audio is processing
        VoiceCallApp.instance.audioProcessor.startProcessing()
        _callDuration.value = 0
        _isMuted.value = false
        _isSpeakerOn.value = false

        // Start duration ticker timer
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                _callDuration.value += 1
                updateNotification(callerName, callType, _callDuration.value)
            }
        }

        // Raise service to Foreground status
        val notification = buildCallNotification(callerName, callType, 0)
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun endCallSession() {
        Log.i(TAG, "Ending call session. Releasing background audio holds.")
        timerJob?.cancel()
        timerJob = null
        
        VoiceCallApp.instance.audioProcessor.stopProcessing()
        VoiceCallApp.instance.callRepository.setActiveCall(null)
        
        stopForeground(true)
        stopSelf()
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        VoiceCallApp.instance.audioProcessor.setMuted(_isMuted.value)
        Log.d(TAG, "Mute toggled: ${_isMuted.value}")
    }

    fun toggleSpeaker() {
        _isSpeakerOn.value = !_isSpeakerOn.value
        Log.d(TAG, "Speaker toggled: ${_isSpeakerOn.value}")
    }

    private fun updateNotification(callerName: String, callType: String, seconds: Int) {
        val notification = buildCallNotification(callerName, callType, seconds)
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun formatTime(seconds: Int): String {
        val m = (seconds / 60)
        val s = (seconds % 60)
        return String.format("%02d:%02d", m, s)
    }

    private fun buildCallNotification(name: String, type: String, seconds: Int): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endCallIntent = Intent(this, CallService::class.java).apply {
            action = ACTION_END_CALL
        }
        val endCallPendingIntent = PendingIntent.getService(
            this, 1, endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val muteIntent = Intent(this, CallService::class.java).apply {
            action = ACTION_TOGGLE_MUTE
        }
        val mutePendingIntent = PendingIntent.getService(
            this, 2, muteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val elapsed = formatTime(seconds)

        return NotificationCompat.Builder(this, "channel_active")
            .setContentTitle("VoiceCall - $type Call Active")
            .setContentText("Connected with $name ($elapsed)")
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .addAction(
                android.R.drawable.ic_media_pause,
                if (_isMuted.value) "Unmute" else "Mute",
                mutePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Hang Up",
                endCallPendingIntent
            )
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        endCallSession()
        Log.d(TAG, "onDestroy completed")
    }
}
