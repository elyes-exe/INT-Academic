package com.example.intapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClassroomDao {
    @Query("SELECT * FROM classrooms")
    fun getAllClassrooms(): Flow<List<ClassroomEntity>>

    @Query("SELECT * FROM classrooms")
    suspend fun getAllClassroomsList(): List<ClassroomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassrooms(classrooms: List<ClassroomEntity>)

    @Query("DELETE FROM classrooms")
    suspend fun clearClassrooms()
}
