package com.example.intapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "classrooms")
data class ClassroomEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val capacity: Int,
    val building: String,
    val status: String
)
