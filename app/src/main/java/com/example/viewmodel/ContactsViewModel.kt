package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VoiceCallApp
import com.example.model.Call
import com.example.model.Contact
import com.example.utils.ContactUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ContactsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VoiceCallApp
    private val contactRepository = app.contactRepository

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val contactsList: StateFlow<List<Contact>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                contactRepository.allContacts
            } else {
                contactRepository.searchContacts(query)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Run first local sync so device lists show immediately on start if possible
        syncDeviceContacts()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun syncDeviceContacts() {
        viewModelScope.launch(Dispatchers.IO) {
            _isSyncing.value = true
            try {
                val list = ContactUtils.loadDeviceContacts(app)
                if (list.isNotEmpty()) {
                    contactRepository.insertAll(list)
                }
            } catch (e: Exception) {
                // Fault-tolerant catch
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun makeDirectCall(contact: Contact) {
        viewModelScope.launch {
            val number = contact.phoneNumbers.split(",").firstOrNull() ?: ""
            if (number.isNotBlank()) {
                val intent = android.content.Intent(android.content.Intent.ACTION_CALL)
                intent.data = android.net.Uri.parse("tel:$number")
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    app.startActivity(intent)
                } catch (e: SecurityException) {
                    // Handle permission not granted
                }
            }
        }
    }
}
