package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey val id: String,
    val name: String,
    val phoneNumbers: String, // Comma-separated if multiple
    val email: String = "",
    val avatarUri: String = "",
    val isVoiceCallUser: Boolean = false,
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L
)
