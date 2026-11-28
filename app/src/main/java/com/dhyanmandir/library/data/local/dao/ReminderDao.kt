package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dhyanmandir.library.data.local.entity.Reminder
import kotlinx.coroutines.flow.Flow

/**
 * A student paired with the latest date their seat fee is paid up to, plus the
 * payment window and total paid, used to work out the fee still owed.
 */
data class DueStudentRow(
    @Embedded val student: com.dhyanmandir.library.data.local.entity.Student,
    val lastTo: String?,
    val firstFrom: String?,
    val totalPaid: Double,
    val reminderId: Long?,
    val postponedDate: String?,
    val status: String?
)

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminders ORDER BY original_due_date DESC")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE student_id = :studentId ORDER BY id DESC LIMIT 1")
    suspend fun getLatestForStudent(studentId: Long): Reminder?

    @Query("SELECT * FROM reminders WHERE student_id = :studentId ORDER BY id DESC")
    fun observeForStudent(studentId: Long): Flow<List<Reminder>>

    /**
     * Students whose paid period has lapsed (no payment, or latest "to date" earlier than
     * [today]). Postponed students are excluded until their postponed date also passes.
     */
    @Query(
        """
        SELECT s.*, p.lastTo, p.firstFrom,
               COALESCE(p.totalPaid, 0) AS totalPaid,
               r.id AS reminderId, r.postponed_date AS postponedDate, r.status AS status
        FROM students s
        LEFT JOIN (
            SELECT student_id,
                   MAX(to_date) AS lastTo,
                   MIN(from_date) AS firstFrom,
                   SUM(amount) AS totalPaid
            FROM payments GROUP BY student_id
        ) p
            ON p.student_id = s.id
        LEFT JOIN reminders r ON r.id = (
            SELECT r2.id FROM reminders r2 WHERE r2.student_id = s.id ORDER BY r2.id DESC LIMIT 1
        )
        WHERE (p.lastTo IS NULL OR p.lastTo < :today)
          AND (r.status IS NULL OR r.status != 'Paid')
          AND (r.postponed_date IS NULL OR r.postponed_date < :today)
        ORDER BY p.lastTo ASC, s.name COLLATE NOCASE
        """
    )
    fun observeDueStudents(today: String): Flow<List<DueStudentRow>>

    @Query("SELECT COUNT(*) FROM students s LEFT JOIN (SELECT student_id, MAX(to_date) AS lastTo FROM payments GROUP BY student_id) p ON p.student_id = s.id LEFT JOIN reminders r ON r.id = (SELECT r2.id FROM reminders r2 WHERE r2.student_id = s.id ORDER BY r2.id DESC LIMIT 1) WHERE (p.lastTo IS NULL OR p.lastTo < :today) AND (r.status IS NULL OR r.status != 'Paid') AND (r.postponed_date IS NULL OR r.postponed_date < :today)")
    fun observeDueCount(today: String): Flow<Int>

    @Insert
    suspend fun insert(reminder: Reminder): Long

    @Update
    suspend fun update(reminder: Reminder)

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): Reminder?

    @Query("SELECT * FROM reminders")
    suspend fun getAllOnce(): List<Reminder>

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}
