package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AxionDao {

    // Sheets
    @Query("SELECT * FROM sheets ORDER BY updatedAt DESC")
    fun observeAllSheets(): Flow<List<SheetEntity>>

    @Query("SELECT * FROM sheets WHERE id = :id LIMIT 1")
    suspend fun getSheetById(id: Long): SheetEntity?

    @Query("SELECT COUNT(*) FROM sheets")
    suspend fun getSheetCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSheet(sheet: SheetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSheets(sheets: List<SheetEntity>)

    @Update
    suspend fun updateSheet(sheet: SheetEntity)

    @Delete
    suspend fun deleteSheet(sheet: SheetEntity)

    // Key Mappings
    @Query("SELECT * FROM key_mappings ORDER BY displayOrder ASC")
    fun observeKeyMappings(): Flow<List<KeyMappingEntity>>

    @Query("SELECT * FROM key_mappings ORDER BY displayOrder ASC")
    suspend fun getKeyMappingsOnce(): List<KeyMappingEntity>

    @Query("SELECT COUNT(*) FROM key_mappings")
    suspend fun getKeyMappingCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKeyMappings(mappings: List<KeyMappingEntity>)

    @Update
    suspend fun updateKeyMapping(mapping: KeyMappingEntity)

    @Query("DELETE FROM key_mappings")
    suspend fun clearKeyMappings()

    // Playback History
    @Query("SELECT * FROM playback_history ORDER BY playedAt DESC")
    fun observeHistory(): Flow<List<PlaybackHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: PlaybackHistoryEntity): Long

    @Query("DELETE FROM playback_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()
}
