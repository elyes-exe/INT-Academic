package com.example.intapp.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StudentDto(val id: String, val name: String, val email: String, val className: String?, val enrollment: String?)

@JsonClass(generateAdapter = true)
data class StaffMemberDto(val id: String, val name: String, val email: String, val position: String?, val department: String?, val joinDate: String?)

@JsonClass(generateAdapter = true)
data class ClassroomDto(val id: String, val name: String, val floor: String?, val capacity: Int?, val classSize: Int?)

@JsonClass(generateAdapter = true)
data class ExamDto(val id: String, val name: String, val status: String?, val startDate: String?, val endDate: String?, val classes: Int?, val className: String?)

@JsonClass(generateAdapter = true)
data class AcademicCatalogue(
    val academicYear: String = "",
    val diplomas: List<DiplomaDto> = emptyList(),
    val sections: List<SectionDto> = emptyList(),
    val classes: List<AcademicClassDto> = emptyList(),
    val teachers: List<TeacherDto> = emptyList(),
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class DiplomaDto(val id: Long = 0, val code: String = "", val name: String = "")

@JsonClass(generateAdapter = true)
data class SectionDto(
    val id: Long = 0,
    val diplomaId: Long = 0,
    val diplomaCode: String = "",
    val code: String = "",
    val name: String = "",
    val classProgram: String? = null,
    val status: String = ""
)

@JsonClass(generateAdapter = true)
data class AcademicClassDto(
    val id: Long = 0,
    val sectionId: Long = 0,
    val name: String = "",
    val academicYear: String = "",
    val studyYear: Int = 0,
    val status: String = "",
    val sectionName: String = "",
    val classProgram: String? = null,
    val diplomaCode: String = ""
)

@JsonClass(generateAdapter = true)
data class AcademicSubjectsResponse(val classInfo: AcademicClassInfo? = null, val subjects: List<AcademicSubjectDto> = emptyList(), val message: String? = null)

@JsonClass(generateAdapter = true)
data class AcademicClassInfo(
    val id: Long = 0,
    val name: String = "",
    val sectionId: Long = 0,
    val sectionName: String = "",
    val sectionCode: String = "",
    val diplomaCode: String = "",
    val academicYear: String = "",
    val studyYear: Int = 0
)

@JsonClass(generateAdapter = true)
data class AcademicSubjectDto(
    val id: Long = 0,
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val sectionName: String = "",
    val className: String = "",
    val semester: String = "",
    val weeklyHours: Int? = null,
    val teacherId: String = "",
    val teacherName: String = "",
    val status: String = ""
)
