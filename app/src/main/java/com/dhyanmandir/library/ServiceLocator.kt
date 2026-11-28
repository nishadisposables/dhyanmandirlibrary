package com.dhyanmandir.library

import android.content.Context
import androidx.room.Room
import com.dhyanmandir.library.data.local.LibraryDatabase
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsCredentialStore

/**
 * Lightweight manual dependency container. A single instance is created by
 * [DhyanMandirApp] and shared across ViewModels via [AppViewModelFactory].
 *
 * Uses a single default Room database for all data (no per-user isolation).
 * Backup/restore is handled via local file export/import.
 */
class ServiceLocator(context: Context) {

    /** Implemented by the Application so long-lived helpers can reach the container. */
    interface Provider {
        val serviceLocator: ServiceLocator
    }

    /** Application context, used by the factory to construct helpers. */
    val appContext = context.applicationContext

    /** Default (single-user) database name used when no user is signed in. */
    private val DEFAULT_DB_NAME = "dhyan_mandir_library.db"







    /** Backward-compatible accessors for callers that do not yet pass a user identifier. */
    val database: LibraryDatabase by lazy {
        Room.databaseBuilder(appContext, LibraryDatabase::class.java, DEFAULT_DB_NAME)
            .addMigrations(LibraryDatabase.MIGRATION_1_2, LibraryDatabase.MIGRATION_2_3, LibraryDatabase.MIGRATION_3_4, LibraryDatabase.MIGRATION_4_5)
            .fallbackToDestructiveMigration()
            .build()
    }

    val repository: LibraryRepository by lazy { LibraryRepository(database) }

    val credentialStore: SheetsCredentialStore get() = SheetsCredentialStore(appContext)

    /** Local database file backup/restore manager. */
    val localBackupManager: LocalBackupManager by lazy { LocalBackupManager(appContext) }

    /** Google Sheets two-way sync manager (offline-first; no-op until configured). */
    val syncManager: com.dhyanmandir.library.sync.SheetsSyncManager by lazy {
        com.dhyanmandir.library.sync.SheetsSyncManager(appContext)
    }
}
