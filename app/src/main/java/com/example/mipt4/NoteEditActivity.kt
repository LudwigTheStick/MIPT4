package com.example.mipt4

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.example.mipt4.data.model.Note
import com.example.mipt4.data.repository.JsonFileNoteRepository
import com.example.mipt4.data.repository.NoteRepository
import com.example.mipt4.data.repository.SqliteNoteRepository
import com.example.mipt4.data.repository.StorageType
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.UUID

class NoteEditActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tilTitle: TextInputLayout
    private lateinit var etTitle: TextInputEditText
    private lateinit var tilContent: TextInputLayout
    private lateinit var etContent: TextInputEditText

    private lateinit var repository: NoteRepository
    private var currentNoteId: String? = null
    private var currentNote: Note? = null
    private var storageType: StorageType = StorageType.SQLITE

    companion object {
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_STORAGE_TYPE = "extra_storage_type"

        fun newIntent(context: Context, noteId: String?, storageType: StorageType): Intent {
            return Intent(context, NoteEditActivity::class.java).apply {
                putExtra(EXTRA_NOTE_ID, noteId)
                putExtra(EXTRA_STORAGE_TYPE, storageType.name)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_note_edit)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.editCoordinator)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val storageName = intent.getStringExtra(EXTRA_STORAGE_TYPE) ?: StorageType.SQLITE.name
        storageType = try {
            StorageType.valueOf(storageName)
        } catch (e: Exception) {
            StorageType.SQLITE
        }

        repository = when (storageType) {
            StorageType.SQLITE -> SqliteNoteRepository(this)
            StorageType.JSON_FILE -> JsonFileNoteRepository(this)
        }

        currentNoteId = intent.getStringExtra(EXTRA_NOTE_ID)

        initViews()
        setupListeners()
        loadNoteData()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.editToolbar)
        tilTitle = findViewById(R.id.tilTitle)
        etTitle = findViewById(R.id.etTitle)
        tilContent = findViewById(R.id.tilContent)
        etContent = findViewById(R.id.etContent)

        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener {
            finish()
        }

        if (currentNoteId == null) {
            toolbar.title = getString(R.string.title_new_note)
        } else {
            toolbar.title = getString(R.string.title_edit_note)
        }
    }

    private fun setupListeners() {
        etTitle.doAfterTextChanged {
            tilTitle.error = null
        }
        etContent.doAfterTextChanged {
            tilContent.error = null
        }
    }

    private fun loadNoteData() {
        currentNoteId?.let { id ->
            val note = repository.getNoteById(id)
            if (note != null) {
                currentNote = note
                etTitle.setText(note.title)
                etContent.setText(note.content)
            } else {
                Toast.makeText(this, R.string.no_notes, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_note_edit, menu)
        val deleteItem = menu.findItem(R.id.menu_delete)
        deleteItem?.isVisible = (currentNoteId != null)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_save -> {
                saveNote()
                true
            }
            R.id.menu_delete -> {
                confirmDeleteNote()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun saveNote() {
        val title = etTitle.text?.toString()?.trim().orEmpty()
        val content = etContent.text?.toString()?.trim().orEmpty()

        var hasError = false

        if (title.isBlank()) {
            tilTitle.error = getString(R.string.error_title_empty)
            hasError = true
        }

        if (content.isBlank()) {
            tilContent.error = getString(R.string.error_content_empty)
            hasError = true
        }

        if (hasError) {
            Toast.makeText(this, R.string.error_fields_required, Toast.LENGTH_SHORT).show()
            return
        }

        val noteId = currentNote?.id ?: UUID.randomUUID().toString()
        val noteToSave = Note(
            id = noteId,
            title = title,
            content = content,
            updatedAt = System.currentTimeMillis()
        )

        val success = repository.saveNote(noteToSave)
        if (success) {
            Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, R.string.error_saving_note, Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDeleteNote() {
        val noteId = currentNoteId ?: return
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(R.string.dialog_delete_message)
            .setPositiveButton(R.string.dialog_confirm) { _, _ ->
                val success = repository.deleteNote(noteId)
                if (success) {
                    Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, R.string.error_deleting_note, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }
}
