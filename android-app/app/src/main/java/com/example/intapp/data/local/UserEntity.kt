package com.example.intapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val id: String,
    val email: String,
    val name: String,
    val role: String,
    val phone: String? = null,
    val profilePicture: String? = null,
    val isVerified: Boolean = false,
    val className: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val isActiveSession: Boolean = false,
    @ColumnInfo(defaultValue = "'pending'") val status: String = "pending"
)
