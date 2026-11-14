package com.example.intapp.ui.timetable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intapp.data.remote.AcademicClassDto
import com.example.intapp.data.remote.AcademicSubjectDto
import com.example.intapp.data.remote.ClassroomDto
import com.example.intapp.data.remote.TeacherDto
import com.example.intapp.data.remote.TimetableRequest
import com.example.intapp.data.local.TimetableEntity
import com.example.intapp.data.repository.ManagementRepository
import com.example.intapp.data.repository.TimetableRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import java.io.IOException

internal val standardTimetableRooms = buildList {
    addAll((1..12).map { "ST$it" })
    addAll((1..15).map { "Labo $it" })
}

internal fun timetableRoomLocation(room: ClassroomDto): String =
    room.floor?.takeIf { it.matches(Regex("(?i)^(ST\\s*\\d+|Labo\\s*\\d+)$")) }
        ?: room.name.takeIf { it.matches(Regex("(?i)^(ST\\s*\\d+|Labo\\s*\\d+)$")) }
        ?: ""

class TimetableViewModel(
    private val repository: TimetableRepository,
    private val managementRepository: ManagementRepository = ManagementRepository()
) : ViewModel() {

    private val _selectedView = MutableStateFlow(TimetableView.DAILY)
    val selectedView: StateFlow<TimetableView> = _selectedView.asStateFlow()

    private val _selectedDay = MutableStateFlow(getCurrentDayOfWeek())
    val selectedDay: StateFlow<String> = _selectedDay.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _editorLoading = MutableStateFlow(false)
    val editorLoading: StateFlow<Boolean> = _editorLoading.asStateFlow()
    private val _editorError = MutableStateFlow<String?>(null)
    val editorError: StateFlow<String?> = _editorError.asStateFlow()
    private val _academicClasses = MutableStateFlow<List<AcademicClassDto>>(emptyList())
    val academicClasses: StateFlow<List<AcademicClassDto>> = _academicClasses.asStateFlow()
    private val _selectedClass = MutableStateFlow<AcademicClassDto?>(null)
    val selectedClass: StateFlow<AcademicClassDto?> = _selectedClass.asStateFlow()
    private val _subjects = MutableStateFlow<List<AcademicSubjectDto>>(emptyList())
    val subjects: StateFlow<List<AcademicSubjectDto>> = _subjects.asStateFlow()
    private val _selectedSubject = MutableStateFlow<AcademicSubjectDto?>(null)
    val selectedSubject: StateFlow<AcademicSubjectDto?> = _selectedSubject.asStateFlow()
    private val _teachers = MutableStateFlow<List<TeacherDto>>(emptyList())
    val teachers: StateFlow<List<TeacherDto>> = _teachers.asStateFlow()
    private val _classrooms = MutableStateFlow<List<ClassroomDto>>(emptyList())
    val classrooms: StateFlow<List<ClassroomDto>> = _classrooms.asStateFlow()
    private val _selectedTeacherId = MutableStateFlow("")
    val selectedTeacherId: StateFlow<String> = _selectedTeacherId.asStateFlow()
    private val _teacherName = MutableStateFlow("")
    val teacherName: StateFlow<String> = _teacherName.asStateFlow()
    private val _selectedClassroom = MutableStateFlow("")
    val selectedClassroom: StateFlow<String> = _selectedClassroom.asStateFlow()

    val timetables: StateFlow<List<TimetableEntity>> = repository.timetablesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setView(view: TimetableView) {
        _selectedView.value = view
    }

    fun setSelectedDay(day: String) {
        _selectedDay.value = day
    }

    fun loadClassOptions() {
        viewModelScope.launch {
            managementRepository.getCatalogue(academicYear()).fold(
                onSuccess = { catalogue -> _academicClasses.value = catalogue.classes },
                onFailure = { _errorMessage.value = it.localizedMessage ?: "Unable to load academic classes." }
            )
        }
    }

    fun loadEditorOptions(initial: TimetableEntity? = null, preferredClassName: String? = null) {
        viewModelScope.launch {
            _editorLoading.value = true
            _editorError.value = null
            _selectedSubject.value = null
            _subjects.value = emptyList()
            _selectedTeacherId.value = ""
            _teacherName.value = ""
            val year = academicYear()
            managementRepository.getCatalogue(year).fold(
                onSuccess = { catalogue ->
                    _academicClasses.value = catalogue.classes
                    val requestedClassName = initial?.className ?: preferredClassName
                    val selected = catalogue.classes.firstOrNull { it.name == requestedClassName }
                        ?: catalogue.classes.firstOrNull()
                    _selectedClass.value = selected
                    if (selected != null) loadSubjects(selected, initial?.subjectName)
                },
                onFailure = { _editorError.value = it.localizedMessage ?: "Unable to load academic classes." }
            )
            managementRepository.getTeachers().fold(
                onSuccess = { teacherList ->
                    _teachers.value = teacherList
                    val existingTeacher = initial?.teacher?.let { name ->
                        teacherList.firstOrNull { teacher ->
                            name == listOf(teacher.fullName, teacher.className).filter(String::isNotBlank).joinToString(" - ") || name == teacher.fullName
                        }
                    }
                    if (existingTeacher != null) selectTeacher(existingTeacher)
                    else if (initial != null && _selectedSubject.value?.teacherId.isNullOrBlank()) _teacherName.value = initial.teacher
                },
                onFailure = { if (_editorError.value == null) _editorError.value = it.localizedMessage ?: "Unable to load teachers." }
            )
            managementRepository.getClassrooms().fold(
                onSuccess = { rooms ->
                    _classrooms.value = rooms
                    val defaultRoom = rooms.firstOrNull { timetableRoomLocation(it).isNotBlank() }?.name
                        ?: standardTimetableRooms.firstOrNull().orEmpty()
                    _selectedClassroom.value = initial?.room?.takeIf(String::isNotBlank) ?: defaultRoom
                },
                onFailure = { if (_editorError.value == null) _editorError.value = it.localizedMessage ?: "Unable to load classrooms." }
            )
            _editorLoading.value = false
        }
    }

    fun selectClass(item: AcademicClassDto) {
        viewModelScope.launch {
            _selectedClass.value = item
            _selectedSubject.value = null
            _selectedTeacherId.value = ""
            _teacherName.value = ""
            _subjects.value = emptyList()
            _editorLoading.value = true
            _editorError.value = null
            loadSubjects(item)
            _editorLoading.value = false
        }
    }

    fun selectSubject(item: AcademicSubjectDto) {
        _selectedSubject.value = item
        _selectedTeacherId.value = item.teacherId
        _teacherName.value = item.teacherName
    }

    fun selectTeacher(teacher: TeacherDto) {
        _selectedTeacherId.value = teacher.id
        _teacherName.value = listOf(teacher.fullName, teacher.className).filter(String::isNotBlank).joinToString(" - ")
    }

    fun setTeacherName(value: String) { _selectedTeacherId.value = ""; _teacherName.value = value }
    fun selectClassroom(value: String) { _selectedClassroom.value = value }

    fun createSchedule(day: String, time: String, onComplete: (Boolean) -> Unit) {
        saveSchedule(null, day, time, onComplete)
    }

    fun updateSchedule(id: String, day: String, time: String, onComplete: (Boolean) -> Unit) {
        saveSchedule(id, day, time, onComplete)
    }

    private fun saveSchedule(id: String?, day: String, time: String, onComplete: (Boolean) -> Unit) {
        val academicClass = _selectedClass.value
        val subject = _selectedSubject.value
        if (academicClass == null || subject == null || _teacherName.value.isBlank() || _selectedClassroom.value.isBlank()) {
            _editorError.value = "Choose a class, subject, teacher, and classroom."
            onComplete(false)
            return
        }
        viewModelScope.launch {
            _editorLoading.value = true
            _editorError.value = null
            val request = TimetableRequest(
                className = academicClass.name,
                academicYear = academicClass.academicYear,
                day = day,
                time = time,
                subject = subject.name,
                subjectId = subject.id,
                teacher = _teacherName.value,
                teacherId = _selectedTeacherId.value,
                classroom = _selectedClassroom.value
            )
            (if (id == null) repository.createTimetable(request) else repository.updateTimetable(id, request)).fold(
                onSuccess = { onComplete(true) },
                onFailure = { _editorError.value = it.localizedMessage ?: "Unable to save the timetable entry."; onComplete(false) }
            )
            _editorLoading.value = false
        }
    }

    fun deleteSchedule(id: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.deleteTimetable(id).fold(
                onSuccess = { onComplete(true) },
                onFailure = { _errorMessage.value = it.localizedMessage ?: "Unable to delete the timetable entry."; onComplete(false) }
            )
        }
    }

    private suspend fun loadSubjects(item: AcademicClassDto, preferredSubjectName: String? = null) {
        managementRepository.getSubjects(item.name, item.academicYear).fold(
            onSuccess = { response ->
                _subjects.value = response.subjects
                val selected = response.subjects.firstOrNull { it.name == preferredSubjectName }
                if (selected != null) selectSubject(selected)
            },
            onFailure = { _editorError.value = it.localizedMessage ?: "Unable to load subjects for this class." }
        )
    }

    private fun academicYear(): String {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val start = if (month >= 9) year else year - 1
        return "$start-${start + 1}"
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _isOffline.value = false
            repository.refreshTimetables().onFailure {
                _isOffline.value = it is IOException
                _errorMessage.value = it.localizedMessage ?: "Unable to load the timetable."
            }
            _isLoading.value = false
        }
    }

    private fun getCurrentDayOfWeek(): String {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MONDAY"
            Calendar.TUESDAY -> "TUESDAY"
            Calendar.WEDNESDAY -> "WEDNESDAY"
            Calendar.THURSDAY -> "THURSDAY"
            Calendar.FRIDAY -> "FRIDAY"
            Calendar.SATURDAY -> "SATURDAY"
            else -> "SUNDAY"
        }
    }
}

enum class TimetableView {
    DAILY, WEEKLY
}
