package com.example.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.example.VoiceCallApp
import com.example.model.Call

class FcmService : Service() {
    companion object {
        private const val TAG = "FcmServiceSim"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "VoIP signal receiver online and listening for FCM peer payloads.")
        return START_STICKY
    }

    /**
     * Testing interface to trigger high-priority push simulated incoming voice-effects caller.
     */
    fun simulateVoipCallerPush(senderNumber: String, senderName: String) {
        Log.d(TAG, "Processing high priority push notification payload for incoming VoIP call from: $senderName")
        
        val rep = VoiceCallApp.instance.callRepository
        val incomingCall = Call(
            callerId = senderName,
            calleeId = "You",
            type = "CARRIER",
            direction = "INCOMING",
            status = "RINGING"
        )
        rep.setActiveCall(incomingCall)

        // Wake screen up and show caller dialog
        val intent = Intent(this, com.example.MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }
}
