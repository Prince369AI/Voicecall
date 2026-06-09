package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.NotificationCompat

class GamerModeService : Service() {

    private lateinit var handlerThread: HandlerThread
    private lateinit var handler: Handler
    private lateinit var gameDetector: com.example.utils.GameDetector

    companion object {
        var isRunning = false
    }

    override fun onCreate() {
        super.onCreate()
        gameDetector = com.example.utils.GameDetector.getInstance(this)
        handlerThread = HandlerThread("GameDetectorThread").apply { start() }
        handler = Handler(handlerThread.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isRunning = true
        startForeground(999, createNotification())
        startPolling()
        return START_STICKY
    }

    private fun startPolling() {
        handler.post(object : Runnable {
            override fun run() {
                if (isRunning) {
                    gameDetector.isGameActive()
                    handler.postDelayed(this, 500)
                }
            }
        })
    }

    private fun createNotification(): android.app.Notification {
        val channelId = "gamer_mode"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Gamer Mode",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Gamer Mode active")
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        handlerThread.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
