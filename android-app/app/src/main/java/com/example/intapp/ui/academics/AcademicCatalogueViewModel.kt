package com.example.intapp.ui.academics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intapp.data.remote.AcademicCatalogue
import com.example.intapp.data.remote.AcademicClassDto
import com.example.intapp.data.remote.AcademicSubjectDto
import com.example.intapp.data.repository.ManagementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AcademicCatalogueViewModel(private val repository: ManagementRepository) : ViewModel() {
    private val _catalogue = MutableStateFlow<AcademicCatalogue?>(null)
    val catalogue: StateFlow<AcademicCatalogue?> = _catalogue.asStateFlow()
    private val _selectedClass = MutableStateFlow<AcademicClassDto?>(null)
    val selectedClass: StateFlow<AcademicClassDto?> = _selectedClass.asStateFlow()
    private val _subjects = MutableStateFlow<List<AcademicSubjectDto>>(emptyList())
    val subjects: StateFlow<List<AcademicSubjectDto>> = _subjects.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun load(className: String?) {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            _catalogue.value = null
            _selectedClass.value = null
            _subjects.value = emptyList()
            repository.getCatalogue(academicYear()).fold(
                onSuccess = { data ->
                    _catalogue.value = data
                    val selection = data.classes.firstOrNull { it.name == className } ?: data.classes.firstOrNull()
                    if (selection != null) loadSubjects(selection)
                },
                onFailure = { _error.value = it.localizedMessage ?: "Unable to load the academic catalogue." }
            )
            _loading.value = false
        }
    }

    fun selectClass(item: AcademicClassDto) {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            _selectedClass.value = item
            _subjects.value = emptyList()
            loadSubjects(item)
            _loading.value = false
        }
    }

    private suspend fun loadSubjects(item: AcademicClassDto) {
        repository.getSubjects(item.name, item.academicYear.ifBlank { academicYear() }).fold(
            onSuccess = { response ->
                _selectedClass.value = _catalogue.value?.classes?.firstOrNull { it.name == item.name } ?: item
                _subjects.value = response.subjects
            },
            onFailure = { _error.value = it.localizedMessage ?: "Unable to load academic subjects." }
        )
    }

    private fun academicYear(): String {
        val calendar = java.util.Calendar.getInstance()
        val year = calendar.get(java.util.Calendar.YEAR)
        val month = calendar.get(java.util.Calendar.MONTH) + 1
        val start = if (month >= 9) year else year - 1
        return "$start-${start + 1}"
    }
}
