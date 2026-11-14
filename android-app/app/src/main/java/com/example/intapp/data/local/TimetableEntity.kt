package com.example.intapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "timetables")
data class TimetableEntity(
    @PrimaryKey
    val id: String,
    val dayOfWeek: String, // MONDAY, TUESDAY, etc.
    val startTime: String,
    val endTime: String,
    val subjectName: String,
    val room: String,
    val targetRole: String,
    @ColumnInfo(defaultValue = "''") val className: String = "",
    @ColumnInfo(defaultValue = "''") val teacher: String = ""
)
