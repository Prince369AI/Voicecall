package com.example.utils

import android.content.Context
import android.provider.CallLog
import android.util.Log
import com.example.model.Call

object CallLogUtils {
    fun loadSystemCallLogs(context: Context): List<Call> {
        val list = ArrayList<Call>()
        try {
            val contentResolver = context.contentResolver
            val cursor = contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls._ID,
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.TYPE,
                    CallLog.Calls.DATE,
                    CallLog.Calls.DURATION
                ),
                null, null, "${CallLog.Calls.DATE} DESC LIMIT 30"
            )

            cursor?.use {
                val numIdx = it.getColumnIndex(CallLog.Calls.NUMBER)
                val typeIdx = it.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = it.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = it.getColumnIndex(CallLog.Calls.DURATION)

                while (it.moveToNext()) {
                    val number = it.getString(numIdx) ?: "Unknown"
                    val systemType = it.getInt(typeIdx)
                    val date = it.getLong(dateIdx)
                    val duration = it.getLong(durIdx)

                    val direction = when (systemType) {
                        CallLog.Calls.INCOMING_TYPE -> "INCOMING"
                        CallLog.Calls.OUTGOING_TYPE -> "OUTGOING"
                        CallLog.Calls.MISSED_TYPE -> "MISSED"
                        else -> "INCOMING"
                    }

                    list.add(
                        Call(
                            callerId = if (direction == "INCOMING") number else "You",
                            calleeId = if (direction == "OUTGOING") number else "You",
                            type = "CARRIER",
                            direction = direction,
                            status = "ENDED",
                            startTime = date,
                            endTime = date + (duration * 1000)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("CallLogUtils", "System Call Log query bypassed: ${e.message}")
        }
        return list
    }
}
