package com.example.utils

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.util.Log

class SoundManager(private val context: Context) {
    companion object {
        private const val TAG = "SoundManager"
    }

    private var toneGenerator: ToneGenerator? = null
    private var ringtonePlayer: MediaPlayer? = null
    private var outgoingRinger: MediaPlayer? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 80)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ToneGenerator system audio node: ${e.message}")
        }
    }

    fun playDialTone(digit: Char) {
        val tone = when (digit) {
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '0' -> ToneGenerator.TONE_DTMF_0
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        try {
            toneGenerator?.startTone(tone, 100)
        } catch (e: Exception) {
            Log.e(TAG, "Dial tone node error: ${e.message}")
        }
    }

    fun startIncomingRingtone() {
        stopIncomingRingtone()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtonePlayer = MediaPlayer.create(context, uri).apply {
                isLooping = true
                start()
            }
            Log.i(TAG, "Ringtone activated.")
        } catch (e: Exception) {
            Log.e(TAG, "Standard ringtone init failure: ${e.message}")
        }
    }

    fun stopIncomingRingtone() {
        ringtonePlayer?.let {
            try {
                if (it.isPlaying) {
                     it.stop()
                }
                it.release()
            } catch (ex: Exception) { /* Silent */ }
            ringtonePlayer = null
            Log.d(TAG, "Ringtone halted.")
        }
    }

    fun startOutgoingRingback() {
        stopOutgoingRingback()
        try {
            // Play a standard dial ring tone
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            outgoingRinger = MediaPlayer.create(context, uri).apply {
                isLooping = true
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Outgoing ringback player failure: ${e.message}")
        }
    }

    fun stopOutgoingRingback() {
        outgoingRinger?.let {
            try {
                if (it.isPlaying) {
                     it.stop()
                }
                it.release()
            } catch (ex: Exception) { /* Silent */ }
            outgoingRinger = null
            Log.d(TAG, "Outgoing ringback halted.")
        }
    }
}
