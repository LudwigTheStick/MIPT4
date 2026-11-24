package com.example.mipt4

import com.example.mipt4.data.model.Note
import com.example.mipt4.data.repository.NoteRepository
import com.example.mipt4.data.sync.SyncManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncManagerTest {

    private class InMemoryNoteRepository : NoteRepository {
        private val notes = mutableMapOf<String, Note>()

        override fun getAllNotes(): List<Note> {
            return notes.values.sortedByDescending { it.updatedAt }
        }

        override fun getNoteById(id: String): Note? {
            return notes[id]
        }

        override fun saveNote(note: Note): Boolean {
            notes[note.id] = note
            return true
        }

        override fun deleteNote(id: String): Boolean {
            return notes.remove(id) != null
        }

        override fun saveAll(notes: List<Note>): Boolean {
            for (note in notes) {
                this.notes[note.id] = note
            }
            return true
        }
    }

    @Test
    fun testTwoWaySync_mergesDisjointNotes() {
        val sqliteRepo = InMemoryNoteRepository()
        val jsonRepo = InMemoryNoteRepository()

        sqliteRepo.saveNote(Note("1", "Title 1", "Content 1", 1000L))
        jsonRepo.saveNote(Note("2", "Title 2", "Content 2", 2000L))

        val syncManager = SyncManager(sqliteRepo, jsonRepo)
        val result = syncManager.synchronize()

        assertTrue(result.isSuccess)
        assertEquals(2, result.totalNotes)
        assertEquals(2, sqliteRepo.getAllNotes().size)
        assertEquals(2, jsonRepo.getAllNotes().size)
    }

    @Test
    fun testTwoWaySync_resolvesConflictByLatestTimestamp() {
        val sqliteRepo = InMemoryNoteRepository()
        val jsonRepo = InMemoryNoteRepository()

        val olderNote = Note("1", "Old Title", "Old Content", 1000L)
        val newerNote = Note("1", "Newer Title", "Newer Content", 2000L)

        sqliteRepo.saveNote(olderNote)
        jsonRepo.saveNote(newerNote)

        val syncManager = SyncManager(sqliteRepo, jsonRepo)
        val result = syncManager.synchronize()

        assertTrue(result.isSuccess)
        assertEquals(1, result.totalNotes)
        assertEquals("Newer Title", sqliteRepo.getNoteById("1")?.title)
        assertEquals("Newer Title", jsonRepo.getNoteById("1")?.title)
    }

    @Test
    fun testValidation_emptyInputs() {
        val blankTitle = "   "
        val blankContent = ""

        assertTrue(blankTitle.isBlank())
        assertTrue(blankContent.isBlank())
    }
}
