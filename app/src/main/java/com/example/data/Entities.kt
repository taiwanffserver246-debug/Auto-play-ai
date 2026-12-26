package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sheets")
data class SheetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val rawNotation: String,
    val bpm: Int,
    val noteCount: Int,
    val chordCount: Int,
    val durationMs: Long,
    val source: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "key_mappings",
    indices = [Index(value = ["robloxKey"], unique = true)]
)
data class KeyMappingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val robloxKey: String,
    val androidKeyCode: Int,
    val keyLabel: String,
    val requiresShift: Boolean,
    val isSupported: Boolean,
    val displayOrder: Int,
    val pitchName: String
)

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sheetId: Long,
    val sheetTitle: String,
    val playedAt: Long = System.currentTimeMillis(),
    val durationMs: Long,
    val notesPlayed: Int,
    val totalNotes: Int,
    val speedMultiplier: Float,
    val transposeSemitones: Int,
    val completed: Boolean,
    val source: String
)
