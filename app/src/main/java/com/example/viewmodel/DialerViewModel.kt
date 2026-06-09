package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VoiceCallApp
import com.example.model.Call
import com.example.model.Contact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DialerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VoiceCallApp
    private val callRepository = app.callRepository
    private val contactRepository = app.contactRepository
    private val preferences = app.preferencesManager

    private val _dialedNumber = MutableStateFlow("")
    val dialedNumber: StateFlow<String> = _dialedNumber.asStateFlow()

    private val _matchedContact = MutableStateFlow<Contact?>(null)
    val matchedContact: StateFlow<Contact?> = _matchedContact.asStateFlow()

    fun appendDigit(digit: Char) {
        if (_dialedNumber.value.length < 20) {
            _dialedNumber.value += digit
            lookupContact(_dialedNumber.value)
        }
    }

    fun removeLastDigit() {
        if (_dialedNumber.value.isNotEmpty()) {
            _dialedNumber.value = _dialedNumber.value.dropLast(1)
            lookupContact(_dialedNumber.value)
        }
    }

    fun clearDialed() {
        _dialedNumber.value = ""
        _matchedContact.value = null
    }

    private fun lookupContact(number: String) {
        viewModelScope.launch {
            if (number.length >= 3) {
                // Remove formatting accents for lookup comparison
                val formattedStr = "%" + number.replace("+", "").replace(" ", "") + "%"
                _matchedContact.value = contactRepository.getContactByPhone(formattedStr)
            } else {
                _matchedContact.value = null
            }
        }
    }

    private val _permissionRequired = MutableStateFlow(false)
    val permissionRequired: StateFlow<Boolean> = _permissionRequired.asStateFlow()

    fun resetPermissionRequired() {
        _permissionRequired.value = false
    }

    private val _simsAvailable = MutableStateFlow<List<com.example.utils.PhoneAccountHelper.SimInfo>>(emptyList())
    val simsAvailable: StateFlow<List<com.example.utils.PhoneAccountHelper.SimInfo>> = _simsAvailable.asStateFlow()

    private val _showSimPicker = MutableStateFlow(false)
    val showSimPicker: StateFlow<Boolean> = _showSimPicker.asStateFlow()

    fun dismissSimPicker() {
        _showSimPicker.value = false
    }

    fun continueCallWithAccount(handle: android.telecom.PhoneAccountHandle?) {
        _showSimPicker.value = false
        placeCallWithHandle(handle)
    }

    fun initiateCall() {
        val number = _dialedNumber.value
        if (number.isBlank()) return

        if (androidx.core.content.ContextCompat.checkSelfPermission(app, android.Manifest.permission.CALL_PHONE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            _permissionRequired.value = true
            return
        }

        viewModelScope.launch {
            val contact = _matchedContact.value ?: contactRepository.getContactByPhone(number)
            
            val helper = com.example.utils.PhoneAccountHelper(app)
            val sims = helper.getAvailableSims()
            _simsAvailable.value = sims

            val telecomManager = app.getSystemService(android.content.Context.TELECOM_SERVICE) as android.telecom.TelecomManager
            val defaultOut = telecomManager.getDefaultOutgoingPhoneAccount(android.telecom.PhoneAccount.SCHEME_TEL)

            if (sims.size <= 1 || defaultOut != null) {
                placeCallWithHandle(defaultOut)
            } else {
                _showSimPicker.value = true
            }
        }
    }

    private fun placeCallWithHandle(handle: android.telecom.PhoneAccountHandle?) {
        val number = _dialedNumber.value
        if (number.isBlank()) return

        val uri = android.net.Uri.parse("tel:$number")
        val extras = android.os.Bundle().apply {
            if (handle != null) {
                putParcelable(android.telecom.TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
            }
        }
        val telecomManager = app.getSystemService(android.content.Context.TELECOM_SERVICE) as android.telecom.TelecomManager
        try {
            telecomManager.placeCall(uri, extras)
        } catch (e: SecurityException) {
            _permissionRequired.value = true
        }
    }
}
