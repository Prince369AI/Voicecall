package com.example.utils

import android.view.Choreographer

class FpsGuard(private val action: () -> Unit) : Choreographer.FrameCallback {
    private var pending = false

    fun request() {
        if (!pending) {
            pending = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        pending = false
        action()
    }
}
