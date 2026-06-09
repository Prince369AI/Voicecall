package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calls")
data class Call(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callerId: String,
    val calleeId: String,
    val type: String, // "VOIP" or "CARRIER"
    val direction: String, // "INCOMING", "OUTGOING", "MISSED"
    val status: String, // "RINGING", "ACTIVE", "HELD", "ENDED"
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long = 0L,
    val effectUsed: String = "Normal",
    val recordingPath: String? = null
)
