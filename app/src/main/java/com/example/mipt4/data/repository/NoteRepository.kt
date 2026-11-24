package com.example.mipt4.data.repository

import com.example.mipt4.data.model.Note

interface NoteRepository {
    fun getAllNotes(): List<Note>
    fun getNoteById(id: String): Note?
    fun saveNote(note: Note): Boolean
    fun deleteNote(id: String): Boolean
    fun saveAll(notes: List<Note>): Boolean
}
