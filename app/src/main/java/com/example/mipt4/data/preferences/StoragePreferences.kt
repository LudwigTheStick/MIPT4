package com.example.mipt4.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.mipt4.data.repository.StorageType

class StoragePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "storage_preferences"
        private const val KEY_STORAGE_TYPE = "selected_storage_type"
    }

    fun getSelectedStorage(): StorageType {
        val name = prefs.getString(KEY_STORAGE_TYPE, StorageType.SQLITE.name)
        return try {
            StorageType.valueOf(name ?: StorageType.SQLITE.name)
        } catch (e: Exception) {
            StorageType.SQLITE
        }
    }

    fun setSelectedStorage(storageType: StorageType) {
        prefs.edit().putString(KEY_STORAGE_TYPE, storageType.name).apply()
    }
}
