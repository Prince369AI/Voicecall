package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.db.AppDatabase
import com.example.repository.CallRepository
import com.example.repository.ContactRepository
import com.example.utils.PreferencesManager
import com.example.dsp.AudioProcessor

class VoiceCallApp : Application() {
    companion object {
        private const val TAG = "VoiceCallApp"
        lateinit var instance: VoiceCallApp
            private set
    }

    // App dependencies exposed as lazy singletons (Simple DI pattern)
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val callRepository: CallRepository by lazy { CallRepository(database.callDao()) }
    val contactRepository: ContactRepository by lazy { ContactRepository(database.contactDao()) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val callRecorder: com.example.utils.CallRecorder by lazy { com.example.utils.CallRecorder(this) }
    val audioProcessor: AudioProcessor by lazy { AudioProcessor() }

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.i(TAG, "Initializing VoiceCallApp...")
        createNotificationChannels()
        
        requestBatteryExemption()
    }

    private fun requestBatteryExemption() {
        val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            try {
                val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = android.net.Uri.parse("package:$packageName")
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Battery intent failed", e)
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channels = listOf(
                NotificationChannel(
                    "channel_incoming",
                    "Incoming Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Used to show fullscreen heads-up incoming call alerts"
                    enableVibration(true)
                    setSound(null, null) // Handled by RingtoneManager in actual player
                },
                NotificationChannel(
                    "channel_active",
                    "Active Calls",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Holds persistent overlay in status bar with end-call actions"
                },
                NotificationChannel(
                    "channel_missed",
                    "Missed Calls",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Alerts about missed phone calls"
                },
                NotificationChannel(
                    "channel_voip",
                    "VoIP Network Service",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "Handles background server sync for VoIP peer exchange"
                },
                NotificationChannel(
                    "channel_alerts",
                    "System Alerts & Errors",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Critical alerts for mic authorization settings"
                },
                NotificationChannel(
                    "channel_system",
                    "System Status Indicator",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "Indicates background telecom operational availability"
                }
            )

            channels.forEach { channel ->
                manager.createNotificationChannel(channel)
            }
            Log.d(TAG, "Successfully initialized 6 Android Notification Channels.")
        }
    }
}
