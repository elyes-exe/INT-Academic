package com.example.intapp.ui.management

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intapp.data.remote.*
import com.example.intapp.data.repository.ManagementRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface ManagementTab {
    data object Students : ManagementTab
    data object Staff : ManagementTab
    data object Teachers : ManagementTab
    data object Classrooms : ManagementTab
    data object Exams : ManagementTab
    data object Accounts : ManagementTab
}

class ManagementViewModel(private val repository: ManagementRepository) : ViewModel() {
    private val _selectedTab = MutableStateFlow<ManagementTab>(ManagementTab.Students)
    val selectedTab: StateFlow<ManagementTab> = _selectedTab.asStateFlow()
    private val _students = MutableStateFlow<List<StudentDto>>(emptyList())
    val students: StateFlow<List<StudentDto>> = _students.asStateFlow()
    private val _teachers = MutableStateFlow<List<TeacherDto>>(emptyList())
    val teachers: StateFlow<List<TeacherDto>> = _teachers.asStateFlow()
    private val _staff = MutableStateFlow<List<StaffMemberDto>>(emptyList())
    val staff: StateFlow<List<StaffMemberDto>> = _staff.asStateFlow()
    private val _accounts = MutableStateFlow<List<AccountDto>>(emptyList())
    val accounts: StateFlow<List<AccountDto>> = _accounts.asStateFlow()
    private val _classrooms = MutableStateFlow<List<ClassroomDto>>(emptyList())
    val classrooms: StateFlow<List<ClassroomDto>> = _classrooms.asStateFlow()
    private val _exams = MutableStateFlow<List<ExamDto>>(emptyList())
    val exams: StateFlow<List<ExamDto>> = _exams.asStateFlow()
    private val _classOptions = MutableStateFlow<List<AcademicClassDto>>(emptyList())
    val classOptions: StateFlow<List<AcademicClassDto>> = _classOptions.asStateFlow()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun selectTab(tab: ManagementTab) { _selectedTab.value = tab; loadData() }
    fun setSearchQuery(query: String) { _searchQuery.value = query }

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (_selectedTab.value) {
                ManagementTab.Students -> repository.getStudents().fold({ _students.value = it }, ::setError)
                ManagementTab.Staff -> repository.getStaff().fold({ _staff.value = it }, ::setError)
                ManagementTab.Teachers -> repository.getTeachers().fold({ _teachers.value = it }, ::setError)
                ManagementTab.Classrooms -> repository.getClassrooms().fold({ _classrooms.value = it }, ::setError)
                ManagementTab.Exams -> repository.getExams().fold({ _exams.value = it }, ::setError)
                ManagementTab.Accounts -> {
                    repository.getAccounts().fold({ _accounts.value = it }, ::setError)
                    repository.getCatalogue(academicYear()).fold({ _classOptions.value = it.classes }, ::setError)
                }
            }
            _isLoading.value = false
        }
    }

    fun assignClass(account: AccountDto, className: String) = updateAccount(account, className = className)
    fun changeRole(account: AccountDto, role: String) = updateAccount(account, role = role)
    fun verifyAccount(account: AccountDto) = updateAccount(account, status = "verified")
    fun rejectAccount(account: AccountDto) = updateAccount(account, status = "rejected")

    fun saveResource(resource: String, id: String?, fields: Map<String, String>, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.saveResource(resource, id, fields).fold(
                onSuccess = { onComplete(true); loadData() },
                onFailure = { setError(it); _isLoading.value = false; onComplete(false) }
            )
        }
    }

    fun deleteResource(resource: String, id: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.deleteResource(resource, id).fold(
                onSuccess = { onComplete(true); loadData() },
                onFailure = { setError(it); _isLoading.value = false; onComplete(false) }
            )
        }
    }

    private fun updateAccount(account: AccountDto, status: String? = null, className: String? = account.className, role: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.updateAccount(account.id, status, className, role).fold(
                onSuccess = { loadData() },
                onFailure = { setError(it); _isLoading.value = false }
            )
        }
    }

    private fun setError(error: Throwable) {
        _errorMessage.value = error.localizedMessage ?: "Unable to load this information."
    }

    private fun academicYear(): String {
        val calendar = java.util.Calendar.getInstance()
        val year = calendar.get(java.util.Calendar.YEAR)
        val month = calendar.get(java.util.Calendar.MONTH) + 1
        val start = if (month >= 9) year else year - 1
        return "$start-${start + 1}"
    }
}
