package com.dhyanmandir.library.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A library member / student. Phone and seat are optional per requirements.
 * [monthlyFee] is the seat fee for one month; it is used to work out how much
 * has been paid and how much is still due when payments are made in parts.
 */
@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String? = null,
    val seatNumber: String? = null,
    val monthlyFee: Double = DEFAULT_MONTHLY_FEE
) {
    companion object {
        /** Fallback monthly seat fee used for students that do not set their own. */
        const val DEFAULT_MONTHLY_FEE = 300.0
    }
}