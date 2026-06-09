package com.example.utils

import android.content.Context
import android.content.SharedPreferences

class OverlayPositionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("overlay_prefs", Context.MODE_PRIVATE)

    fun savePosition(x: Int, y: Int) {
        prefs.edit().putInt("overlay_x", x).putInt("overlay_y", y).apply()
    }

    fun loadPosition(): Pair<Int, Int> {
        val x = prefs.getInt("overlay_x", dpToPx(16))
        val y = prefs.getInt("overlay_y", dpToPx(48))
        return Pair(x, y)
    }

    fun getSnapPosition(x: Int, y: Int, screenW: Int, screenH: Int): Pair<Int, Int> {
        // Snap to top-left, top-right, or top-center
        val ySnap = dpToPx(16) // Close to top edge
        val xSnap = if (x < screenW / 3) {
            dpToPx(16)
        } else if (x > screenW * 2 / 3) {
            screenW - dpToPx(280 + 16) // Width + margins
        } else {
            (screenW - dpToPx(280)) / 2
        }
        return Pair(xSnap, ySnap)
    }

    fun resetToDefault() {
        prefs.edit().remove("overlay_x").remove("overlay_y").apply()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * android.content.res.Resources.getSystem().displayMetrics.density).toInt()
    }
}
