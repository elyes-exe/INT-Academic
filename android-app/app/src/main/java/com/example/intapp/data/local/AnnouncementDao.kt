package com.example.intapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY date DESC")
    fun getAllAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements")
    suspend fun getAllAnnouncementsList(): List<AnnouncementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(announcements: List<AnnouncementEntity>)

    @androidx.room.Transaction
    suspend fun replaceAll(announcements: List<AnnouncementEntity>) {
        clearAnnouncements()
        if (announcements.isNotEmpty()) insertAnnouncements(announcements)
    }

    @Query("DELETE FROM announcements")
    suspend fun clearAnnouncements()

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteById(id: String)
}
