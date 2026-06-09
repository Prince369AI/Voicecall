package com.example.utils

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Handler
import android.os.Looper

class GameDetector private constructor(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private var lastResult = false
    private var lastResultTime: Long = 0
    private val CACHE_DURATION_MS = 400L

    companion object {
        @Volatile
        private var instance: GameDetector? = null

        fun getInstance(context: Context): GameDetector {
            return instance ?: synchronized(this) {
                instance ?: GameDetector(context.applicationContext).also { instance = it }
            }
        }
    }

    private val gameKeywords = listOf(
        "game", "gaming", "pubg", "freefire", "cod", "bgmi",
        "minecraft", "roblox", "clash", "brawl", "arena",
        "legends", "mobile", "strike", "battle", "royale"
    )

    fun isGameActive(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastResultTime < CACHE_DURATION_MS) {
            return lastResult
        }

        val prefs = PreferencesManager(context)
        val customGames = prefs.customGamePackages

        val foregroundApp = getForegroundAppUsageStats() ?: getForegroundAppActivityManager()
        
        lastResult = if (foregroundApp != null) {
            isGamePackage(foregroundApp, customGames)
        } else {
            false
        }
        
        lastResultTime = now
        return lastResult
    }

    private fun getForegroundAppUsageStats(): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 5000, end)
            return stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun getForegroundAppActivityManager(): String? {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return am.getRunningTasks(1).firstOrNull()?.topActivity?.packageName
    }

    private fun isGamePackage(packageName: String, customGames: Set<String>): Boolean {
        if (customGames.contains(packageName)) return true
        
        val pm = context.packageManager
        try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (appInfo.category == ApplicationInfo.CATEGORY_GAME) {
                    return true
                }
            }
            if ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
                return true
            }
        } catch (e: Exception) {
            // Ignored
        }

        val nameLower = packageName.lowercase()
        return gameKeywords.any { nameLower.contains(it) }
    }
}
