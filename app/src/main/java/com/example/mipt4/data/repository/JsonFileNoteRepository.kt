package com.example.mipt4.data.repository

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import com.example.mipt4.data.model.Note
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class JsonFileNoteRepository(context: Context) : NoteRepository {
    private val atomicFile = AtomicFile(File(context.applicationContext.filesDir, FILE_NAME))
    private val lock = Any()

    companion object {
        private const val TAG = "JsonFileNoteRepository"
        private const val FILE_NAME = "notes.json"
        private const val KEY_ID = "id"
        private const val KEY_TITLE = "title"
        private const val KEY_CONTENT = "content"
        private const val KEY_UPDATED_AT = "updated_at"
    }

    override fun getAllNotes(): List<Note> = synchronized(lock) {
        val notes = mutableListOf<Note>()
        if (!atomicFile.baseFile.exists()) {
            return notes
        }

        try {
            val jsonString = atomicFile.openRead().bufferedReader().use { it.readText() }
            if (jsonString.isBlank()) {
                return notes
            }

            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                notes.add(
                    Note(
                        id = jsonObject.getString(KEY_ID),
                        title = jsonObject.getString(KEY_TITLE),
                        content = jsonObject.getString(KEY_CONTENT),
                        updatedAt = jsonObject.optLong(KEY_UPDATED_AT, System.currentTimeMillis())
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading notes from JSON file", e)
        }

        // Sort by updatedAt descending
        return notes.sortedByDescending { it.updatedAt }
    }

    override fun getNoteById(id: String): Note? = synchronized(lock) {
        return getAllNotes().find { it.id == id }
    }

    override fun saveNote(note: Note): Boolean = synchronized(lock) {
        val currentNotes = getAllNotes().toMutableList()
        val existingIndex = currentNotes.indexOfFirst { it.id == note.id }

        if (existingIndex >= 0) {
            currentNotes[existingIndex] = note
        } else {
            currentNotes.add(note)
        }

        return writeNotesToFile(currentNotes)
    }

    override fun deleteNote(id: String): Boolean = synchronized(lock) {
        val currentNotes = getAllNotes().toMutableList()
        val removed = currentNotes.removeAll { it.id == id }
        if (removed) {
            return writeNotesToFile(currentNotes)
        }
        return false
    }

    override fun saveAll(notes: List<Note>): Boolean = synchronized(lock) {
        val map = mutableMapOf<String, Note>()
        // If there are duplicate IDs in the incoming list, later ones or existing ones are merged
        for (note in getAllNotes()) {
            map[note.id] = note
        }
        for (note in notes) {
            val existing = map[note.id]
            if (existing == null || note.updatedAt >= existing.updatedAt) {
                map[note.id] = note
            }
        }
        return writeNotesToFile(map.values.toList())
    }

    private fun writeNotesToFile(notes: List<Note>): Boolean {
        val jsonArray = JSONArray()
        for (note in notes) {
            val jsonObject = JSONObject().apply {
                put(KEY_ID, note.id)
                put(KEY_TITLE, note.title)
                put(KEY_CONTENT, note.content)
                put(KEY_UPDATED_AT, note.updatedAt)
            }
            jsonArray.put(jsonObject)
        }

        var fos: FileOutputStream? = null
        return try {
            fos = atomicFile.startWrite()
            val writer = fos.bufferedWriter()
            writer.write(jsonArray.toString(2))
            writer.flush()
            atomicFile.finishWrite(fos)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write notes atomically to JSON file", e)
            if (fos != null) {
                atomicFile.failWrite(fos)
            }
            false
        }
    }
}
