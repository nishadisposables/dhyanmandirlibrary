package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import com.dhyanmandir.library.data.local.entity.Student
import kotlinx.coroutines.flow.Flow

/**
 * A student together with the latest date their seat fee is paid up to (null = never),
 * plus the totals needed to work out the fee still owed on their paid window.
 */
data class StudentWithPaidTo(
    @Embedded val student: Student,
    val lastTo: String?,
    val firstFrom: String?,
    val totalPaid: Double,
    val postponedDate: String?
)

/** Seat-wise income aggregation for a month/year. */
data class SeatRevenueRow(
    val seatNumber: String?,
    val studentName: String,
    val cashTotal: Double,
    val onlineTotal: Double,
    val total: Double
)

@Dao
interface SeatDao {

    /**
     * Every student paired with their max paid-to date, the window their payments span
     * and the total they have paid; drives the seat grid + drawer.
     */
    @Query(
        """
        SELECT s.*, p.lastTo, p.firstFrom, COALESCE(p.totalPaid, 0) AS totalPaid, r.postponed_date AS postponedDate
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
        ORDER BY s.seatNumber, s.name COLLATE NOCASE
        """
    )
    fun observeStudentsWithPaidTo(): Flow<List<StudentWithPaidTo>>

    /**
     * Seat-wise revenue grouped by the student's seat. Filter by either [month] (yyyy-MM)
     * or [year] (yyyy) using the payment period, matching the income queries elsewhere.
     */
    @Query(
        """
        SELECT s.seatNumber AS seatNumber,
               s.name AS studentName,
               SUM(CASE WHEN p.payment_mode = 'Cash' THEN p.amount ELSE 0 END) AS cashTotal,
               SUM(CASE WHEN p.payment_mode = 'Online' THEN p.amount ELSE 0 END) AS onlineTotal,
               SUM(p.amount) AS total
        FROM payments p
        JOIN students s ON s.id = p.student_id
        WHERE (:month IS NULL OR substr(p.to_date,1,7) = :month OR substr(p.from_date,1,7) = :month)
          AND (:year IS NULL OR substr(p.to_date,1,4) = :year OR substr(p.from_date,1,4) = :year)
          AND (:search IS NULL OR lower(s.name) LIKE '%' || lower(:search) || '%' OR lower(s.seatNumber) LIKE '%' || lower(:search) || '%')
        GROUP BY p.student_id
        ORDER BY s.seatNumber, s.name COLLATE NOCASE
        """
    )
    fun observeSeatRevenue(month: String?, year: String?, search: String?): Flow<List<SeatRevenueRow>>
}
