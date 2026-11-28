package com.dhyanmandir.library.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A seat-fee payment made by a student.
 * [fromDate] / [toDate] are ISO yyyy-MM-dd strings; [fromTime] / [toTime] are HH:mm strings;
 * [paymentTimestamp] is epoch millis. The seat fee date range can span part of a month
 * (e.g. some seats paid for February while others remain due in March).
 */
@Entity(
    tableName = "payments",
    foreignKeys = [ForeignKey(
        entity = Student::class,
        parentColumns = ["id"],
        childColumns = ["student_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("student_id")]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "student_id") val studentId: Long,
    val amount: Double,
    @ColumnInfo(name = "payment_mode") val paymentMode: PaymentMode,
    @ColumnInfo(name = "from_date") val fromDate: String,
    @ColumnInfo(name = "to_date") val toDate: String,
    @ColumnInfo(name = "from_time") val fromTime: String = "00:00",
    @ColumnInfo(name = "to_time") val toTime: String = "23:59",
    @ColumnInfo(name = "payment_timestamp") val paymentTimestamp: Long,
    val remarks: String? = null
)
