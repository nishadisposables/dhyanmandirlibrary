package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dhyanmandir.library.data.local.entity.Payment
import kotlinx.coroutines.flow.Flow

/** A payment joined with the student's name, used by the payment list / edit UI. */
data class PaymentWithStudent(
    @Embedded val payment: Payment,
    val studentName: String
)

@Dao
interface PaymentDao {

    @Query("SELECT * FROM payments ORDER BY payment_timestamp DESC")
    fun observeAll(): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE student_id = :studentId ORDER BY payment_timestamp DESC")
    fun observeForStudent(studentId: Long): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE student_id = :studentId ORDER BY payment_timestamp DESC")
    suspend fun getForStudentOnce(studentId: Long): List<Payment>

    @Insert
    suspend fun insert(payment: Payment): Long

    /** Update an existing payment in place (row id is kept, so Sheets sync overwrites it). */
    @Update
    suspend fun update(payment: Payment): Int

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getById(id: Long): Payment?

    /** The payment covering the longest period - i.e. the one that drives "paid up to". */
    @Query("SELECT * FROM payments WHERE student_id = :studentId ORDER BY to_date DESC, payment_timestamp DESC, id DESC LIMIT 1")
    suspend fun getLatestForStudent(studentId: Long): Payment?

    /** All payments with the student's name attached, newest first. */
    @Query(
        "SELECT p.*, s.name AS studentName FROM payments p " +
            "INNER JOIN students s ON s.id = p.student_id " +
            "ORDER BY p.payment_timestamp DESC, p.id DESC"
    )
    fun observeAllWithStudent(): Flow<List<PaymentWithStudent>>

    /**
     * Filtered income search. All parameters are optional; null/blank means "no filter".
     * Date range compares ISO strings, which is lexicographically correct.
     */
    @Query(
        """
        SELECT * FROM payments
        WHERE (:studentName IS NULL OR student_id IN (SELECT id FROM students WHERE name LIKE '%' || :studentName || '%'))
          AND (:mode IS NULL OR payment_mode = :mode)
          AND (:minAmount IS NULL OR amount >= :minAmount)
          AND (:maxAmount IS NULL OR amount <= :maxAmount)
          AND (:fromDate IS NULL OR to_date >= :fromDate)
          AND (:toDate IS NULL OR from_date <= :toDate)
          AND (:month IS NULL OR substr(to_date,1,7) = :month OR substr(from_date,1,7) = :month)
          AND (:year IS NULL OR substr(to_date,1,4) = :year OR substr(from_date,1,4) = :year)
        ORDER BY payment_timestamp DESC
        """
    )
    fun search(
        studentName: String? = null,
        mode: String? = null,
        minAmount: Double? = null,
        maxAmount: Double? = null,
        fromDate: String? = null,
        toDate: String? = null,
        month: String? = null,
        year: String? = null
    ): Flow<List<Payment>>

    @Query("SELECT SUM(amount) FROM payments WHERE (:fromDate IS NULL OR to_date >= :fromDate) AND (:toDate IS NULL OR from_date <= :toDate) AND (:month IS NULL OR substr(to_date,1,7) = :month OR substr(from_date,1,7) = :month) AND (:year IS NULL OR substr(to_date,1,4) = :year OR substr(from_date,1,4) = :year)")
    fun sumAmounts(
        fromDate: String? = null,
        toDate: String? = null,
        month: String? = null,
        year: String? = null
    ): Flow<Double?>

    @Query("SELECT SUM(amount) FROM payments WHERE substr(to_date,1,7) = :month OR substr(from_date,1,7) = :month")
    fun sumForMonth(month: String): Flow<Double?>

    @Query("SELECT SUM(amount) FROM payments")
    fun observeTotal(): Flow<Double?>

    @Query("SELECT * FROM payments")
    suspend fun getAllOnce(): List<Payment>

    @Query("DELETE FROM payments")
    suspend fun deleteAll()

    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun deleteById(id: Long)
}
