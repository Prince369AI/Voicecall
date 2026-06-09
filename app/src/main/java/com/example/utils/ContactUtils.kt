package com.example.utils

import android.content.Context
import android.provider.ContactsContract
import android.util.Log
import com.example.model.Contact

object ContactUtils {
    fun loadDeviceContacts(context: Context): List<Contact> {
        val contactList = ArrayList<Contact>()
        val contentResolver = context.contentResolver
        
        try {
            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
                ),
                null, null, null
            )

            cursor?.use {
                val idIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)

                while (it.moveToNext()) {
                    val id = it.getString(idIdx) ?: ""
                    val name = it.getString(nameIdx) ?: "Unknown"
                    val number = it.getString(numberIdx) ?: ""
                    val photoUri = it.getString(photoIdx) ?: ""

                    if (number.isNotEmpty()) {
                        contactList.add(
                            Contact(
                                id = id,
                                name = name,
                                phoneNumbers = number,
                                avatarUri = photoUri,
                                isVoiceCallUser = (id.hashCode() % 3 == 0), // Emulate VoIP statuses based on ID
                                isOnline = (id.hashCode() % 5 == 0)
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ContactUtils", "READ_CONTACTS permission or ContentResolver issue: ${e.message}")
        }
        return contactList
    }

    fun formatPhoneNumber(raw: String): String {
        return raw.replace("\\s+".toRegex(), "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
    }

    fun getInitials(name: String): String {
        val parts = name.trim().split("\\s+".toRegex())
        return when {
            parts.isEmpty() || parts[0].isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }
}
