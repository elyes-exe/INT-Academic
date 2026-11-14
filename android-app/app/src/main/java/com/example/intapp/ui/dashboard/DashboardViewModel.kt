package com.example.intapp.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intapp.data.remote.DashboardSummary
import com.example.intapp.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DashboardViewModel(private val repository: DashboardRepository) : ViewModel() {
    private val _summary = MutableStateFlow<DashboardSummary?>(null)
    val summary: StateFlow<DashboardSummary?> = _summary.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun refresh(role: String?) {
        if (role?.lowercase() !in listOf("admin", "student")) { _summary.value = null; return }
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            repository.loadSummary().fold({ _summary.value = it }, { _error.value = it.localizedMessage ?: "Unable to load the dashboard." })
            _loading.value = false
        }
    }
}
