package com.dhyanmandir.library.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Library settings. Single row table with id = 1.
 * Stores general library configuration.
 */
@Entity(tableName = "library_settings")
data class LibrarySettings(
    @PrimaryKey val id: Int = SETTINGS_ID,
    val title: String = "Dhyan Mandir Library",
    val email: String = "",
    val message: String = ""
) {
    companion object {
        const val SETTINGS_ID = 1
    }
}