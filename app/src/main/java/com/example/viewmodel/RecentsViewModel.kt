package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VoiceCallApp
import com.example.model.Call
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RecentsFilter { ALL, MISSED }

class RecentsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VoiceCallApp
    private val callRepository = app.callRepository

    private val _currentFilter = MutableStateFlow(RecentsFilter.ALL)
    val currentFilter: StateFlow<RecentsFilter> = _currentFilter.asStateFlow()

    val logList: StateFlow<List<Call>> = combine(
        callRepository.allCalls,
        _currentFilter
    ) { allLogs, filter ->
        when (filter) {
            RecentsFilter.ALL -> allLogs
            RecentsFilter.MISSED -> allLogs.filter { it.direction == "MISSED" }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun changeFilter(filter: RecentsFilter) {
        _currentFilter.value = filter
    }

    fun makeCallFromLog(call: Call) {
        viewModelScope.launch {
            val number = if (call.callerId == "You") call.calleeId else call.callerId
            val intent = android.content.Intent(android.content.Intent.ACTION_CALL)
            intent.data = android.net.Uri.parse("tel:$number")
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                VoiceCallApp.instance.startActivity(intent)
            } catch (e: SecurityException) {
                // Handle permission not granted
            }
        }
    }

    fun deleteCallLogEntry(call: Call) {
        viewModelScope.launch {
            VoiceCallApp.instance.database.callDao().delete(call)
        }
    }

    fun clearLog() {
        viewModelScope.launch {
            callRepository.clearAll()
        }
    }
}
