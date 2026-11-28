package com.dhyanmandir.library.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row of seats with a user-defined number range. The library owner defines the
 * seat count, start number and end number for each row from Settings. Seat numbers in
 * a row are the integers from [startNumber] to [endNumber].
 *
 * [rowIndex] controls display order. [rowLabel] is an optional human name (e.g. "Front").
 */
@Entity(tableName = "seat_rows")
data class SeatRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rowIndex: Int,
    val rowLabel: String? = null,
    val seatCount: Int,
    val startNumber: Int,
    val endNumber: Int
)
