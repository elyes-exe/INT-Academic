package com.example.intapp.ui.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intapp.data.local.AnnouncementEntity
import com.example.intapp.data.repository.AnnouncementRepository
import com.example.intapp.data.remote.AnnouncementPdf
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.IOException

class AnnouncementsViewModel(private val repository: AnnouncementRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _selectedRoleFilter = MutableStateFlow("ALL")
    val selectedRoleFilter: StateFlow<String> = _selectedRoleFilter.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.announcementsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setRoleFilter(role: String) { _selectedRoleFilter.value = role }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _isOffline.value = false
            repository.refreshAnnouncements().onFailure {
                _isOffline.value = it is IOException
                _errorMessage.value = it.localizedMessage ?: "Unable to load announcements."
            }
            _isLoading.value = false
        }
    }

    fun createAnnouncement(title: String, content: String, target: String, priority: String, date: String, attachment: AnnouncementPdf?, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.createAnnouncement(title, content, target, priority, date, attachment)
            _errorMessage.value = result.exceptionOrNull()?.localizedMessage
            onComplete(result.isSuccess)
        }
    }

    fun updateAnnouncement(id: String, title: String, content: String, target: String, priority: String, date: String, attachment: AnnouncementPdf?, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateAnnouncement(id, title, content, target, priority, date, attachment)
            _errorMessage.value = result.exceptionOrNull()?.localizedMessage
            if (result.isSuccess) refresh()
            onComplete(result.isSuccess)
        }
    }

    fun deleteAnnouncement(id: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteAnnouncement(id)
            _errorMessage.value = result.exceptionOrNull()?.localizedMessage
            if (result.isSuccess) refresh()
            onComplete(result.isSuccess)
        }
    }
}
