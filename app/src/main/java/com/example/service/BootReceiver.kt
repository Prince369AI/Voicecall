package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.VoiceCallApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i("BootReceiver", "Device startup registered.")
            val prefs = VoiceCallApp.instance.preferencesManager
            if (prefs.isStartOnBootEnabled) {
                Log.i("BootReceiver", "StartOnBoot enabled. Activating listener sync service.")
                val serviceIntent = Intent(context, CallService::class.java).apply {
                    action = CallService.ACTION_START_CALL
                    putExtra(CallService.EXTRA_CALLER_NAME, "Startup Watcher")
                }
                try {
                    context?.startForegroundService(serviceIntent)
                } catch (e: Exception) {
                    context?.startService(serviceIntent)
                }
            }
        }
    }
}
