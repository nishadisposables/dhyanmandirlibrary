package com.dhyanmandir.library.util

import com.dhyanmandir.library.data.local.entity.SeatRow

/** A single seat on the grid: its number (as shown/stored) and the row it belongs to. */
data class Seat(
    val number: Int,
    val rowIndex: Int,
    val rowLabel: String?
)

/**
 * Expands user-defined [SeatRow] ranges into the concrete list of seats shown on the
 * Dashboard grid. Each row supplies its own start/end numbers, so numbering is fully
 * controlled by the library owner (no global scheme).
 */
object SeatScheme {

    /** All seats, grouped by row, preserving row order. */
    fun seatsByRow(rows: List<SeatRow>): List<Pair<SeatRow, List<Seat>>> =
        rows.sortedBy { it.rowIndex }.map { row ->
            val seats = buildList {
                // Guard against inverted ranges; only emit start..end ascending.
                val from = row.startNumber
                val to = row.endNumber
                if (to >= from) {
                    for (n in from..to) add(Seat(n, row.rowIndex, row.rowLabel))
                }
            }
            row to seats
        }

    /** Flat list of every defined seat number. */
    fun allSeatNumbers(rows: List<SeatRow>): List<Int> =
        seatsByRow(rows).flatMap { it.second.map { seat -> seat.number } }

    /** True if [seatNumber] is one of the configured seats. */
    fun isValidSeat(rows: List<SeatRow>, seatNumber: Int): Boolean =
        allSeatNumbers(rows).contains(seatNumber)

    /** Validates a row's fields; returns an error message or null if consistent. */
    fun validateRow(seatCount: Int, startNumber: Int, endNumber: Int): String? {
        if (seatCount <= 0) return "Seat count must be at least 1"
        if (endNumber < startNumber) return "End number must be >= start number"
        val expected = endNumber - startNumber + 1
        if (expected != seatCount) {
            return "Range $startNumber–$endNumber has $expected seats, not $seatCount"
        }
        return null
    }
}
