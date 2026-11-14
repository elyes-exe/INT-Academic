package com.example.intapp.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
    val id: Long = 0,
    val className: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val message: String = "",
    val attachmentUrl: String? = null,
    val attachmentName: String? = null,
    val attachmentType: String? = null,
    val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class ChatMessagesResponse(val className: String? = null, val messages: List<ChatMessageDto>? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class ChatMessageRequest(val message: String, val className: String? = null)

@JsonClass(generateAdapter = true)
data class PostedChatMessageResponse(val message: ChatMessageDto? = null)

@JsonClass(generateAdapter = true)
data class LearningMaterialDto(
    val id: Long = 0,
    val className: String = "",
    val subjectId: Long = 0,
    val subjectName: String = "",
    val title: String = "",
    val fileName: String = "",
    val fileUrl: String = "",
    val uploadedBy: String = "",
    val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class LearningMaterialsResponse(val materials: List<LearningMaterialDto>? = null, val className: String? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class LearningMaterialResponse(val material: LearningMaterialDto? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class InternshipDto(
    val id: Long = 0,
    val title: String = "",
    val company: String = "",
    val description: String = "",
    val className: String = "",
    val subjectId: Long = 0,
    val subjectName: String = "",
    val contactEmail: String = "intyathrebstage@gmail.com",
    val deadline: String? = null,
    val status: String = "open",
    val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class InternshipsResponse(val internships: List<InternshipDto>? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class InternshipResponse(val internship: InternshipDto? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class InternshipRequest(
    val id: Long? = null,
    val title: String,
    val company: String,
    val description: String,
    val className: String,
    val subjectId: Long,
    val contactEmail: String = "intyathrebstage@gmail.com",
    val deadline: String? = null,
    val status: String = "open"
)

@JsonClass(generateAdapter = true)
data class InternshipApplicationDto(
    val id: Long = 0,
    val internshipId: Long = 0,
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val cvName: String = "",
    val status: String = "submitted",
    val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class InternshipApplicationsResponse(val applications: List<InternshipApplicationDto>? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class AnnouncementAttachmentResponse(val attachmentUrl: String? = null, val attachmentName: String? = null, val message: String? = null)

data class AnnouncementPdf(val name: String, val bytes: ByteArray)
