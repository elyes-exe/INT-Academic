package com.example.intapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val content: String,
    val author: String,
    val date: String,
    val targetRole: String,
    @ColumnInfo(defaultValue = "'Normal'") val priority: String = "Normal",
    val attachmentUrl: String? = null,
    val attachmentName: String? = null
)
