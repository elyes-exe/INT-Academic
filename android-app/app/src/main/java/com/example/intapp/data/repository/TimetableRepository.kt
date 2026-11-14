package com.example.intapp.data.repository

import com.example.intapp.data.local.TimetableDao
import com.example.intapp.data.local.TimetableEntity
import com.example.intapp.data.remote.IntApiService
import com.example.intapp.data.remote.TimetableRequest
import com.example.intapp.data.remote.RetrofitClient
import com.example.intapp.data.remote.requireData
import com.example.intapp.data.remote.requireSuccess
import kotlinx.coroutines.flow.Flow

class TimetableRepository(
    private val timetableDao: TimetableDao,
    private val api: IntApiService = RetrofitClient.apiService
) {
    val timetablesFlow: Flow<List<TimetableEntity>> = timetableDao.getAllTimetables()

    suspend fun refreshTimetables(): Result<Int> = runCatching {
        val items = api.getDashboardItems("timetable").requireData("data") { it.data }
        val rows = items.map(::toEntity)
        timetableDao.replaceAll(rows)
        rows.size
    }

    suspend fun createTimetable(request: TimetableRequest): Result<Unit> = runCatching {
        val item = api.createDashboardItem("timetable", request.toBody()).requireData("item") { it.item }
        timetableDao.insertTimetables(listOf(toEntity(item)))
        refreshTimetables()
        Unit
    }

    suspend fun updateTimetable(id: String, request: TimetableRequest): Result<Unit> = runCatching {
        val body = request.toBody() + ("id" to (id.toLongOrNull() ?: id))
        val item = api.updateDashboardItem("timetable", body).requireData("item") { it.item }
        timetableDao.insertTimetables(listOf(toEntity(item)))
        refreshTimetables()
        Unit
    }

    private fun TimetableRequest.toBody(): Map<String, Any> = mapOf(
            "className" to className,
            "academicYear" to academicYear,
            "day" to day,
            "time" to time,
            "subject" to subject,
            "subjectId" to subjectId,
            "teacher" to teacher,
            "teacherId" to teacherId,
            "classroom" to classroom
        )

    suspend fun deleteTimetable(id: String): Result<Unit> = runCatching {
        api.deleteDashboardItem("timetable", id).requireSuccess()
        timetableDao.deleteById(id)
        refreshTimetables()
        Unit
    }

    private fun toEntity(item: com.example.intapp.data.remote.DashboardItem): TimetableEntity {
        val slot = item.time.orEmpty().split(" - ", limit = 2)
        return TimetableEntity(
            id = item.idAsString(),
            dayOfWeek = item.day.orEmpty().uppercase(),
            startTime = slot.firstOrNull().orEmpty(),
            endTime = slot.getOrNull(1).orEmpty(),
            subjectName = item.subject.orEmpty(),
            room = item.classroom.orEmpty(),
            targetRole = "ALL",
            className = item.className.orEmpty(),
            teacher = item.teacher.orEmpty()
        )
    }
}
