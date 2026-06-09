package com.example.utils

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallRecorder(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false
    private var currentRecordingFile: File? = null

    companion object {
        private const val TAG = "CallRecorder"
    }

    fun startRecording(phoneNumber: String): String? {
        if (isRecording) {
            return currentRecordingFile?.absolutePath
        }

        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeNumber = phoneNumber.replace(Regex("[^a-zA-Z0-9]"), "_")
            val fileName = "call_rec_${safeNumber}_${timestamp}.m4a"
            
            // App-specific internal storage directory
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            currentRecordingFile = File(dir, fileName)

            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(currentRecordingFile!!.absolutePath)
                prepare()
                start()
            }

            isRecording = true
            Log.i(TAG, "Recording started: ${currentRecordingFile?.absolutePath}")
            return currentRecordingFile?.absolutePath

        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
            return null
        }
    }

    fun stopRecording(): String? {
        if (!isRecording) return null

        return try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
            isRecording = false
            Log.i(TAG, "Recording stopped: ${currentRecordingFile?.absolutePath}")
            currentRecordingFile?.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop recording", e)
            isRecording = false
            null
        } finally {
            mediaRecorder = null
        }
    }

    fun isCurrentlyRecording(): Boolean = isRecording
    
    fun getCurrentRecordingPath(): String? = if (isRecording) currentRecordingFile?.absolutePath else null
}
