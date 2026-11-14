package com.example.intapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {
    @Query("SELECT * FROM timetables")
    fun getAllTimetables(): Flow<List<TimetableEntity>>

    @Query("SELECT * FROM timetables")
    suspend fun getAllTimetablesList(): List<TimetableEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetables(timetables: List<TimetableEntity>)

    @androidx.room.Transaction
    suspend fun replaceAll(timetables: List<TimetableEntity>) {
        clearTimetables()
        if (timetables.isNotEmpty()) insertTimetables(timetables)
    }

    @Query("DELETE FROM timetables")
    suspend fun clearTimetables()

    @Query("DELETE FROM timetables WHERE id = :id")
    suspend fun deleteById(id: String)
}
