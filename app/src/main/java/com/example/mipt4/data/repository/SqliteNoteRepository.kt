package com.example.mipt4.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.mipt4.data.model.Note
import com.example.mipt4.data.sqlite.NoteDatabaseHelper

class SqliteNoteRepository(context: Context) : NoteRepository {
    private val dbHelper = NoteDatabaseHelper(context.applicationContext)

    override fun getAllNotes(): List<Note> {
        val notes = mutableListOf<Note>()
        val db = dbHelper.readableDatabase
        val projection = arrayOf(
            NoteDatabaseHelper.COLUMN_ID,
            NoteDatabaseHelper.COLUMN_TITLE,
            NoteDatabaseHelper.COLUMN_CONTENT,
            NoteDatabaseHelper.COLUMN_UPDATED_AT
        )

        db.query(
            NoteDatabaseHelper.TABLE_NOTES,
            projection,
            null,
            null,
            null,
            null,
            "${NoteDatabaseHelper.COLUMN_UPDATED_AT} DESC"
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_ID)
            val titleIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_TITLE)
            val contentIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_CONTENT)
            val updatedAtIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_UPDATED_AT)

            while (cursor.moveToNext()) {
                val note = Note(
                    id = cursor.getString(idIndex),
                    title = cursor.getString(titleIndex),
                    content = cursor.getString(contentIndex),
                    updatedAt = cursor.getLong(updatedAtIndex)
                )
                notes.add(note)
            }
        }
        return notes
    }

    override fun getNoteById(id: String): Note? {
        val db = dbHelper.readableDatabase
        val projection = arrayOf(
            NoteDatabaseHelper.COLUMN_ID,
            NoteDatabaseHelper.COLUMN_TITLE,
            NoteDatabaseHelper.COLUMN_CONTENT,
            NoteDatabaseHelper.COLUMN_UPDATED_AT
        )

        db.query(
            NoteDatabaseHelper.TABLE_NOTES,
            projection,
            "${NoteDatabaseHelper.COLUMN_ID} = ?",
            arrayOf(id),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val idIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_ID)
                val titleIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_TITLE)
                val contentIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_CONTENT)
                val updatedAtIndex = cursor.getColumnIndexOrThrow(NoteDatabaseHelper.COLUMN_UPDATED_AT)

                return Note(
                    id = cursor.getString(idIndex),
                    title = cursor.getString(titleIndex),
                    content = cursor.getString(contentIndex),
                    updatedAt = cursor.getLong(updatedAtIndex)
                )
            }
        }
        return null
    }

    override fun saveNote(note: Note): Boolean {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(NoteDatabaseHelper.COLUMN_ID, note.id)
            put(NoteDatabaseHelper.COLUMN_TITLE, note.title)
            put(NoteDatabaseHelper.COLUMN_CONTENT, note.content)
            put(NoteDatabaseHelper.COLUMN_UPDATED_AT, note.updatedAt)
        }
        val result = db.insertWithOnConflict(
            NoteDatabaseHelper.TABLE_NOTES,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        return result != -1L
    }

    override fun deleteNote(id: String): Boolean {
        val db = dbHelper.writableDatabase
        val rowsDeleted = db.delete(
            NoteDatabaseHelper.TABLE_NOTES,
            "${NoteDatabaseHelper.COLUMN_ID} = ?",
            arrayOf(id)
        )
        return rowsDeleted > 0
    }

    override fun saveAll(notes: List<Note>): Boolean {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        return try {
            for (note in notes) {
                val values = ContentValues().apply {
                    put(NoteDatabaseHelper.COLUMN_ID, note.id)
                    put(NoteDatabaseHelper.COLUMN_TITLE, note.title)
                    put(NoteDatabaseHelper.COLUMN_CONTENT, note.content)
                    put(NoteDatabaseHelper.COLUMN_UPDATED_AT, note.updatedAt)
                }
                db.insertWithOnConflict(
                    NoteDatabaseHelper.TABLE_NOTES,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            db.endTransaction()
        }
    }
}
