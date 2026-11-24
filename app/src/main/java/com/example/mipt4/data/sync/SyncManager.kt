package com.example.mipt4.data.sync

import com.example.mipt4.data.model.Note
import com.example.mipt4.data.repository.NoteRepository

data class SyncResult(
    val totalNotes: Int,
    val sqliteAddedOrUpdated: Int,
    val jsonAddedOrUpdated: Int,
    val isSuccess: Boolean
)

class SyncManager(
    private val sqliteRepository: NoteRepository,
    private val jsonRepository: NoteRepository
) {
    fun synchronize(): SyncResult {
        return try {
            val sqliteNotes = sqliteRepository.getAllNotes()
            val jsonNotes = jsonRepository.getAllNotes()

            val sqliteMap = sqliteNotes.associateBy { it.id }
            val jsonMap = jsonNotes.associateBy { it.id }

            val allIds = sqliteMap.keys + jsonMap.keys
            val mergedNotes = mutableListOf<Note>()

            var sqliteUpdates = 0
            var jsonUpdates = 0

            for (id in allIds) {
                val fromSqlite = sqliteMap[id]
                val fromJson = jsonMap[id]

                val chosenNote: Note = when {
                    fromSqlite != null && fromJson != null -> {
                        if (fromSqlite.updatedAt >= fromJson.updatedAt) {
                            if (fromSqlite != fromJson) jsonUpdates++
                            fromSqlite
                        } else {
                            if (fromSqlite != fromJson) sqliteUpdates++
                            fromJson
                        }
                    }
                    fromSqlite != null -> {
                        jsonUpdates++
                        fromSqlite
                    }
                    fromJson != null -> {
                        sqliteUpdates++
                        fromJson
                    }
                    else -> continue
                }
                mergedNotes.add(chosenNote)
            }

            // Save merged notes to both repositories
            val sqliteSuccess = sqliteRepository.saveAll(mergedNotes)
            val jsonSuccess = jsonRepository.saveAll(mergedNotes)

            SyncResult(
                totalNotes = mergedNotes.size,
                sqliteAddedOrUpdated = sqliteUpdates,
                jsonAddedOrUpdated = jsonUpdates,
                isSuccess = sqliteSuccess && jsonSuccess
            )
        } catch (e: Exception) {
            e.printStackTrace()
            SyncResult(
                totalNotes = 0,
                sqliteAddedOrUpdated = 0,
                jsonAddedOrUpdated = 0,
                isSuccess = false
            )
        }
    }
}
