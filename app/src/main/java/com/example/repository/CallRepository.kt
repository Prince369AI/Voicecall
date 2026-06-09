package com.example.repository

import com.example.db.CallDao
import com.example.model.Call
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CallRepository(private val callDao: CallDao) {
    val allCalls: Flow<List<Call>> = callDao.getAll()
    val missedCalls: Flow<List<Call>> = callDao.getByDirection("MISSED")
    val carrierCalls: Flow<List<Call>> = callDao.getByType("CARRIER")

    private val _activeCall = MutableStateFlow<Call?>(null)
    val activeCall: StateFlow<Call?> = _activeCall.asStateFlow()

    suspend fun insertCall(call: Call): Long {
        return callDao.insert(call)
    }

    suspend fun updateCall(call: Call) {
        callDao.update(call)
    }

    fun setActiveCall(call: Call?) {
        _activeCall.value = call
    }

    suspend fun clearAll() {
        callDao.deleteAll()
    }
}
