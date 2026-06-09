package com.example.ui.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.VideoProfile
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import kotlinx.coroutines.launch
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import com.example.MainActivity
import com.example.R
import com.example.VoiceCallApp
import com.example.utils.FpsGuard
import com.example.utils.OverlayPositionManager
import java.lang.ref.WeakReference

object FloatingCallOverlay {

    private var currentView: View? = null
    private var windowManager: WeakReference<WindowManager>? = null
    private var isExpanded = false
    private val handler = Handler(Looper.getMainLooper())
    private var dismissRunnable: Runnable? = null
    
    fun show(context: Context, call: Call) {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = WeakReference(wm)
        
        val posManager = OverlayPositionManager(context)
        val pos = posManager.loadPosition()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) 
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY 
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = pos.first
        params.y = pos.second
        
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.overlay_floating_call, null)
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        
        setupView(view, context, wm, params, call, posManager)
        
        animateIn(view)
        
        try {
            wm.addView(view, params)
            currentView = view
        } catch (e: Exception) {
            e.printStackTrace()
        }

        dismissRunnable = Runnable { dismiss() }
        handler.postDelayed(dismissRunnable!!, 30_000)
    }

    private fun setupView(view: View, context: Context, wm: WindowManager, params: WindowManager.LayoutParams, call: Call, posManager: OverlayPositionManager) {
        val num = call.details?.handle?.schemeSpecificPart ?: "Unknown"
        
        view.findViewById<TextView>(R.id.tv_caller_name)?.text = num
        view.findViewById<TextView>(R.id.tv_caller_number)?.text = num
        
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val contact = VoiceCallApp.instance.contactRepository.getContactByPhone(num)
            if (contact != null) {
                handler.post {
                    view.findViewById<TextView>(R.id.tv_caller_name)?.text = contact.name
                }
            }
        }

        val btnAnswer = view.findViewById<ImageButton>(R.id.btn_answer)
        val btnDecline = view.findViewById<ImageButton>(R.id.btn_decline)
        val btnExpand = view.findViewById<ImageButton>(R.id.btn_expand)
        val dragHandle = view.findViewById<View>(R.id.drag_handle)

        val fpsGuardUpdate = {
            if (currentView != null && currentView?.isAttachedToWindow == true) {
                wm.updateViewLayout(currentView, params)
            }
        }
        val fpsGuard = FpsGuard { fpsGuardUpdate() }

        btnAnswer?.setOnClickListener {
            cancelDismissTimer()
            call.answer(VideoProfile.STATE_AUDIO_ONLY)
            val prefs = VoiceCallApp.instance.preferencesManager
            val presets = com.example.model.VoicePreset.defaultPresets()
            val preset = presets.find { it.name == prefs.defaultPreset } ?: presets[0]
            VoiceCallApp.instance.audioProcessor.startProcessing(preset)
            dismiss()
        }

        btnDecline?.setOnClickListener {
            cancelDismissTimer()
            call.reject(false, null)
            dismiss()
        }

        btnExpand?.setOnClickListener {
            cancelDismissTimer()
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
            dismiss()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        dragHandle?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    fpsGuard.request()
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val metrics = context.resources.displayMetrics
                    val snap = posManager.getSnapPosition(params.x, params.y, metrics.widthPixels, metrics.heightPixels)
                    params.x = snap.first
                    params.y = snap.second
                    fpsGuard.request()
                    posManager.savePosition(params.x, params.y)
                    true
                }
                else -> false
            }
        }
        
        pulseAnimation(btnAnswer)
    }

    private fun animateIn(view: View) {
        val anim = ValueAnimator.ofFloat(-200f, 0f)
        anim.duration = 300
        anim.interpolator = DecelerateInterpolator(1.5f)
        anim.addUpdateListener {
            view.translationY = it.animatedValue as Float
        }
        anim.start()
    }

    private fun pulseAnimation(view: View?) {
        if (view == null) return
        val anim = ValueAnimator.ofFloat(1f, 1.04f, 1f)
        anim.duration = 800
        anim.repeatCount = ValueAnimator.INFINITE
        anim.addUpdateListener {
            val scale = it.animatedValue as Float
            view.scaleX = scale
            view.scaleY = scale
        }
        anim.start()
    }

    fun dismiss() {
        val wm = windowManager?.get()
        if (currentView != null && wm != null) {
            val view = currentView!!
            val anim = ValueAnimator.ofFloat(0f, -200f)
            anim.duration = 250
            anim.addUpdateListener {
                view.translationY = it.animatedValue as Float
            }
            anim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    try {
                        wm.removeView(currentView)
                    } catch (e: Exception) {}
                    currentView = null
                }
            })
            anim.start()
        }
    }
    
    private fun cancelDismissTimer() {
        dismissRunnable?.let { handler.removeCallbacks(it) }
    }
}
