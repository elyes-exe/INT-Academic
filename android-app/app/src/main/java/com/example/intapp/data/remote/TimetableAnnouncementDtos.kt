package com.example.intapp.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DashboardItemsResponse(val data: List<DashboardItem>? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class DashboardItem(
    val id: Any? = null,
    val name: String? = null,
    val title: String? = null,
    val content: String? = null,
    val email: String? = null,
    val className: String? = null,
    @Json(name = "class") val studentClass: String? = null,
    val enrollment: String? = null,
    val position: String? = null,
    val department: String? = null,
    val joinDate: String? = null,
    val floor: String? = null,
    val capacity: Int? = null,
    val classSize: Int? = null,
    val status: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val classes: Int? = null,
    val day: String? = null,
    val time: String? = null,
    val subject: String? = null,
    val teacher: String? = null,
    val classroom: String? = null,
    val target: String? = null,
    val priority: String? = null,
    val date: String? = null,
    val attachmentUrl: String? = null,
    val attachmentName: String? = null
) {
    fun idAsString(): String = when (val value = id) {
        is Number -> value.toLong().toString()
        null -> ""
        else -> value.toString()
    }
}

@JsonClass(generateAdapter = true)
data class DashboardItemResponse(val item: DashboardItem? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class TeacherDto(val id: String = "", val fullName: String = "", val className: String = "")

@JsonClass(generateAdapter = true)
data class TeachersResponse(val teachers: List<TeacherDto>? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class DashboardSummary(
    val counts: DashboardCounts? = null,
    val latestAnnouncements: List<DashboardItem>? = null,
    val recentActivity: List<ActivityItem>? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class DashboardCounts(
    val students: Int = 0,
    val staff: Int = 0,
    val classrooms: Int = 0,
    val exams: Int = 0,
    val announcements: Int = 0,
    val timetable: Int = 0,
    val accounts: Int = 0,
    val pendingAccounts: Int = 0
)

@JsonClass(generateAdapter = true)
data class ActivityItem(val action: String = "", val resource: String = "", val itemLabel: String? = null, val createdAt: String? = null)

@JsonClass(generateAdapter = true)
data class AnnouncementRequest(val title: String, val content: String, val target: String, val priority: String, val date: String)

@JsonClass(generateAdapter = true)
data class TimetableRequest(
    val className: String,
    val academicYear: String,
    val day: String,
    val time: String,
    val subject: String,
    val subjectId: Long,
    val teacher: String,
    val teacherId: String,
    val classroom: String
)
