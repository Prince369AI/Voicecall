package com.example.repository

import com.example.db.ContactDao
import com.example.model.Contact
import kotlinx.coroutines.flow.Flow

class ContactRepository(private val contactDao: ContactDao) {
    val allContacts: Flow<List<Contact>> = contactDao.getAll()

    fun searchContacts(query: String): Flow<List<Contact>> {
        return contactDao.search("%$query%")
    }

    suspend fun getContactByPhone(number: String): Contact? {
        return contactDao.getByPhone("%$number%")
    }

    suspend fun insertContact(contact: Contact) {
        contactDao.insert(contact)
    }

    suspend fun insertAll(contacts: List<Contact>) {
        contactDao.insertAll(contacts)
    }

    suspend fun updateOnlineStatus(id: String, isOnline: Boolean) {
        contactDao.updateOnlineStatus(id, isOnline, System.currentTimeMillis())
    }
}
