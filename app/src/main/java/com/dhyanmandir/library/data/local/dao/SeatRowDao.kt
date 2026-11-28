package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dhyanmandir.library.data.local.entity.SeatRow
import kotlinx.coroutines.flow.Flow

@Dao
interface SeatRowDao {

    @Query("SELECT * FROM seat_rows ORDER BY rowIndex ASC")
    fun observeAll(): Flow<List<SeatRow>>

    @Query("SELECT * FROM seat_rows ORDER BY rowIndex ASC")
    suspend fun getAll(): List<SeatRow>

    @Upsert
    suspend fun upsert(row: SeatRow): Long

    @Query("DELETE FROM seat_rows WHERE id = :id")
    suspend fun delete(id: Long)

    /** Replace the whole layout atomically (used when the owner redefines rows). */
    @Query("DELETE FROM seat_rows")
    suspend fun deleteAll()
}
