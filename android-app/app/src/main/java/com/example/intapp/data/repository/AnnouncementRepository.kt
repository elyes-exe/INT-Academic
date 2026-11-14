package com.example.intapp.data.repository

import com.example.intapp.data.local.AnnouncementDao
import com.example.intapp.data.local.AnnouncementEntity
import com.example.intapp.data.remote.IntApiService
import com.example.intapp.data.remote.RetrofitClient
import com.example.intapp.data.remote.AnnouncementPdf
import com.example.intapp.data.remote.requireData
import com.example.intapp.data.remote.requireSuccess
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class AnnouncementRepository(
    private val announcementDao: AnnouncementDao,
    private val api: IntApiService = RetrofitClient.apiService
) {
    val announcementsFlow: Flow<List<AnnouncementEntity>> = announcementDao.getAllAnnouncements()

    suspend fun refreshAnnouncements(): Result<Int> = runCatching {
        val items = api.getDashboardItems("announcements").requireData("data") { it.data }
        val rows = items.map(::toEntity)
        announcementDao.replaceAll(rows)
        rows.size
    }

    suspend fun createAnnouncement(
        title: String,
        content: String,
        target: String,
        priority: String,
        date: String,
        attachment: AnnouncementPdf? = null
    ): Result<Unit> = runCatching {
        val response = api.createDashboardItem("announcements", mapOf(
            "title" to title,
            "content" to content,
            "target" to target,
            "priority" to priority,
            "date" to date
        )).requireData("item") { it.item }
        val uploaded = attachment?.let { uploadAnnouncementAttachment(response.idAsString(), it) }
        announcementDao.insertAnnouncements(listOf(toEntity(response).copy(attachmentUrl = uploaded?.attachmentUrl, attachmentName = uploaded?.attachmentName)))
    }

    suspend fun updateAnnouncement(id: String, title: String, content: String, target: String, priority: String, date: String, attachment: AnnouncementPdf? = null): Result<Unit> = runCatching {
        val body = mutableMapOf<String, Any>(
            "id" to (id.toLongOrNull() ?: id), "title" to title, "content" to content,
            "target" to target, "priority" to priority, "date" to date
        )
        val item = api.updateDashboardItem("announcements", body).requireData("item") { it.item }
        val uploaded = attachment?.let { uploadAnnouncementAttachment(item.idAsString(), it) }
        announcementDao.insertAnnouncements(listOf(toEntity(item).copy(
            attachmentUrl = uploaded?.attachmentUrl ?: item.attachmentUrl,
            attachmentName = uploaded?.attachmentName ?: item.attachmentName
        )))
    }

    private suspend fun uploadAnnouncementAttachment(id: String, attachment: AnnouncementPdf) = api.uploadAnnouncementAttachment(
        id,
        MultipartBody.Part.createFormData(
            "file", attachment.name,
            attachment.bytes.toRequestBody("application/pdf".toMediaType())
        )
    ).requireSuccess()

    suspend fun deleteAnnouncement(id: String): Result<Unit> = runCatching {
        api.deleteDashboardItem("announcements", id).requireSuccess()
        announcementDao.deleteById(id)
    }

    private fun toEntity(item: com.example.intapp.data.remote.DashboardItem) = AnnouncementEntity(
        id = item.idAsString(),
        title = item.title.orEmpty(),
        content = item.content.orEmpty(),
        author = "",
        date = item.date.orEmpty(),
        targetRole = item.target.orEmpty(),
        priority = item.priority ?: "Normal",
        attachmentUrl = item.attachmentUrl,
        attachmentName = item.attachmentName
    )
}
