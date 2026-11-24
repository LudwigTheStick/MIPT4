package com.example.mipt4

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mipt4.data.model.Note
import com.example.mipt4.data.preferences.StoragePreferences
import com.example.mipt4.data.repository.JsonFileNoteRepository
import com.example.mipt4.data.repository.NoteRepository
import com.example.mipt4.data.repository.SqliteNoteRepository
import com.example.mipt4.data.repository.StorageType
import com.example.mipt4.data.sync.SyncManager
import com.example.mipt4.ui.NoteAdapter
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var spinnerStorage: Spinner
    private lateinit var rvNotes: RecyclerView
    private lateinit var tvEmptyNotes: TextView
    private lateinit var fabAddNote: FloatingActionButton

    private lateinit var storagePreferences: StoragePreferences
    private lateinit var sqliteRepository: NoteRepository
    private lateinit var jsonRepository: NoteRepository
    private lateinit var currentRepository: NoteRepository

    private lateinit var noteAdapter: NoteAdapter
    private var currentStorageType: StorageType = StorageType.SQLITE
    private var isSpinnerInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainCoordinator)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        storagePreferences = StoragePreferences(this)
        sqliteRepository = SqliteNoteRepository(this)
        jsonRepository = JsonFileNoteRepository(this)

        currentStorageType = storagePreferences.getSelectedStorage()
        updateCurrentRepository()

        initViews()
        setupStorageSpinner()
        setupRecyclerView()
        setupFab()
    }

    override fun onResume() {
        super.onResume()
        loadNotes()
    }

    private fun updateCurrentRepository() {
        currentRepository = when (currentStorageType) {
            StorageType.SQLITE -> sqliteRepository
            StorageType.JSON_FILE -> jsonRepository
        }
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        spinnerStorage = findViewById(R.id.spinnerStorage)
        rvNotes = findViewById(R.id.rvNotes)
        tvEmptyNotes = findViewById(R.id.tvEmptyNotes)
        fabAddNote = findViewById(R.id.fabAddNote)

        setSupportActionBar(toolbar)
    }

    private fun setupStorageSpinner() {
        val storageOptions = arrayOf(
            getString(R.string.storage_sqlite),
            getString(R.string.storage_json)
        )

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            storageOptions
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        spinnerStorage.adapter = spinnerAdapter
        val initialPosition = if (currentStorageType == StorageType.SQLITE) 0 else 1
        spinnerStorage.setSelection(initialPosition, false)

        spinnerStorage.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isSpinnerInitialized) {
                    isSpinnerInitialized = true
                    return
                }

                val newStorageType = if (position == 0) StorageType.SQLITE else StorageType.JSON_FILE
                if (newStorageType != currentStorageType) {
                    currentStorageType = newStorageType
                    storagePreferences.setSelectedStorage(newStorageType)
                    updateCurrentRepository()
                    loadNotes()

                    val messageRes = if (newStorageType == StorageType.SQLITE) {
                        R.string.storage_switched_to_sqlite
                    } else {
                        R.string.storage_switched_to_json
                    }
                    Toast.makeText(this@MainActivity, messageRes, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter { note ->
            openNoteEdit(note)
        }
        rvNotes.layoutManager = LinearLayoutManager(this)
        rvNotes.adapter = noteAdapter
    }

    private fun setupFab() {
        fabAddNote.setOnClickListener {
            openNoteEdit(null)
        }
    }

    private fun openNoteEdit(note: Note?) {
        val intent = NoteEditActivity.newIntent(this, note?.id, currentStorageType)
        startActivity(intent)
    }

    private fun loadNotes() {
        val notes = currentRepository.getAllNotes()
        noteAdapter.updateNotes(notes)

        if (notes.isEmpty()) {
            tvEmptyNotes.visibility = View.VISIBLE
            rvNotes.visibility = View.GONE
        } else {
            tvEmptyNotes.visibility = View.GONE
            rvNotes.visibility = View.VISIBLE
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_sync -> {
                performSync()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun performSync() {
        val syncManager = SyncManager(sqliteRepository, jsonRepository)
        val result = syncManager.synchronize()

        if (result.isSuccess) {
            loadNotes()
            val message = getString(
                R.string.sync_success,
                result.totalNotes,
                result.sqliteAddedOrUpdated,
                result.jsonAddedOrUpdated
            )
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, R.string.sync_failed, Toast.LENGTH_SHORT).show()
        }
    }
}
