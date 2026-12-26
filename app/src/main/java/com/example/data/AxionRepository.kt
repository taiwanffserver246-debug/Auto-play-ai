package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class AxionRepository(
    private val dao: AxionDao,
    val settingsStore: SettingsDataStore
) {
    val allSheets: Flow<List<SheetEntity>> = dao.observeAllSheets()
    val allKeyMappings: Flow<List<KeyMappingEntity>> = dao.observeKeyMappings()
    val allHistory: Flow<List<PlaybackHistoryEntity>> = dao.observeHistory()
    val settings: Flow<AxionSettings> = settingsStore.settingsFlow

    suspend fun ensureSeeded() {
        if (dao.getKeyMappingCount() == 0) {
            dao.insertKeyMappings(DefaultPianoData.buildDefaultKeyMappings())
        }
        if (dao.getSheetCount() == 0) {
            dao.insertSheets(DefaultPianoData.buildStarterSheets())
        }
    }

    suspend fun getSheetById(id: Long): SheetEntity? = dao.getSheetById(id)

    suspend fun getKeyMappingsOnce(): List<KeyMappingEntity> {
        if (dao.getKeyMappingCount() == 0) {
            dao.insertKeyMappings(DefaultPianoData.buildDefaultKeyMappings())
        }
        return dao.getKeyMappingsOnce()
    }

    suspend fun saveSheet(sheet: SheetEntity): Long {
        return if (sheet.id == 0L) {
            dao.insertSheet(sheet.copy(updatedAt = System.currentTimeMillis()))
        } else {
            dao.updateSheet(sheet.copy(updatedAt = System.currentTimeMillis()))
            sheet.id
        }
    }

    suspend fun deleteSheet(sheet: SheetEntity) = dao.deleteSheet(sheet)

    suspend fun updateKeyMapping(mapping: KeyMappingEntity) = dao.updateKeyMapping(mapping)

    suspend fun resetDefaultKeyMappings() {
        dao.clearKeyMappings()
        dao.insertKeyMappings(DefaultPianoData.buildDefaultKeyMappings())
    }

    suspend fun addHistoryEntry(entry: PlaybackHistoryEntity) = dao.insertHistory(entry)

    suspend fun deleteHistoryById(id: Long) = dao.deleteHistoryById(id)

    suspend fun clearHistory() = dao.clearHistory()

    companion object {
        @Volatile
        private var INSTANCE: AxionRepository? = null

        fun getInstance(context: Context): AxionRepository {
            return INSTANCE ?: synchronized(this) {
                val appCtx = context.applicationContext
                val db = AxionDatabase.getInstance(appCtx)
                INSTANCE ?: AxionRepository(db.axionDao(), SettingsDataStore(appCtx))
                    .also { INSTANCE = it }
            }
        }
    }
}
