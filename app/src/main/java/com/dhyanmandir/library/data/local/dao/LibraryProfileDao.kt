package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.local.entity.LibrarySettings
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryProfileDao {

    @Query("SELECT * FROM library_profile WHERE id = :id")
    fun observe(id: Int = LibraryProfile.PROFILE_ID): Flow<LibraryProfile?>

    @Query("SELECT * FROM library_profile WHERE id = :id")
    suspend fun get(id: Int = LibraryProfile.PROFILE_ID): LibraryProfile?

    @Upsert
    suspend fun upsert(profile: LibraryProfile)

    // ---- Library Settings ----

    @Query("SELECT * FROM library_settings WHERE id = :id")
    suspend fun getSettings(id: Int = LibrarySettings.SETTINGS_ID): LibrarySettings?

    @Upsert
    suspend fun upsertSettings(settings: LibrarySettings)
}
