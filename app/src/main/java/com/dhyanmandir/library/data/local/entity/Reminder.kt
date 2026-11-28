package com.dhyanmandir.library.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A dues reminder for a student. Created when a student's paid "to date" lapses.
 * [whatsappReply] stores an optional reply/note captured after messaging the student.
 */
@Entity(
    tableName = "reminders",
    foreignKeys = [ForeignKey(
        entity = Student::class,
        parentColumns = ["id"],
        childColumns = ["student_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("student_id")]
)
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "student_id") val studentId: Long,
    @ColumnInfo(name = "original_due_date") val originalDueDate: String,
    @ColumnInfo(name = "postponed_date") val postponedDate: String? = null,
    val remarks: String? = null,
    val status: ReminderStatus = ReminderStatus.Pending,
    @ColumnInfo(name = "whatsapp_reply") val whatsappReply: String? = null
)
