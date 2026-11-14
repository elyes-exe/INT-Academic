package com.example.intapp.data.repository

import com.example.intapp.data.remote.*

class ManagementRepository(private val api: IntApiService = RetrofitClient.apiService) {
    suspend fun getStudents(): Result<List<StudentDto>> = runCatching {
        api.getDashboardItems("students").requireData("data") { response ->
            response.data?.map { item -> StudentDto(item.idAsString(), item.name.orEmpty(), item.email.orEmpty(), item.studentClass, item.enrollment) }
        }
    }

    suspend fun getTeachers(): Result<List<TeacherDto>> = runCatching {
        api.getTeachers().requireData("teachers") { it.teachers }
    }

    suspend fun getStaff(): Result<List<StaffMemberDto>> = runCatching {
        api.getDashboardItems("staff").requireData("data") { response ->
            response.data?.map { StaffMemberDto(it.idAsString(), it.name.orEmpty(), it.email.orEmpty(), it.position, it.department, it.joinDate) }
        }
    }

    suspend fun getClassrooms(): Result<List<ClassroomDto>> = runCatching {
        api.getDashboardItems("classrooms").requireData("data") { response ->
            response.data?.map { ClassroomDto(it.idAsString(), it.name.orEmpty(), it.floor, it.capacity, it.classSize) }
        }
    }

    suspend fun getExams(): Result<List<ExamDto>> = runCatching {
        api.getDashboardItems("exams").requireData("data") { response ->
            response.data?.map { ExamDto(it.idAsString(), it.name.orEmpty(), it.status, it.startDate, it.endDate, it.classes, it.className) }
        }
    }

    suspend fun getAccounts(): Result<List<AccountDto>> = runCatching {
        api.getAccounts().requireData("accounts") { it.accounts }
    }

    suspend fun getCatalogue(academicYear: String): Result<AcademicCatalogue> = runCatching {
        api.getAcademicCatalogue(academicYear).requireSuccess()
    }

    suspend fun getSubjects(className: String, academicYear: String): Result<AcademicSubjectsResponse> = runCatching {
        api.getAcademicSubjects(className, academicYear).requireSuccess()
    }

    suspend fun saveResource(resource: String, id: String?, fields: Map<String, String>): Result<Unit> = runCatching {
        val body = fields.mapValues { (key, value) ->
            if ((resource == "classrooms" && key in listOf("capacity", "classSize")) || (resource == "exams" && key == "classes")) {
                value.toIntOrNull() ?: throw IllegalArgumentException("Enter a valid number.")
            } else value
        }.toMutableMap<String, Any>()
        if (id.isNullOrBlank()) {
            api.createDashboardItem(resource, body).requireData("item") { it.item }
        } else {
            body["id"] = id.toLongOrNull() ?: id
            api.updateDashboardItem(resource, body).requireData("item") { it.item }
        }
        Unit
    }

    suspend fun deleteResource(resource: String, id: String): Result<Unit> = runCatching {
        api.deleteDashboardItem(resource, id).requireSuccess()
    }

    suspend fun updateAccount(accountId: String, status: String? = null, className: String? = null, role: String? = null): Result<AccountDto> = runCatching {
        val result = api.updateAccount(AccountUpdateRequest(accountId, role = role, status = status, className = className))
            .requireData("account") { it.account }
        result
    }
}
