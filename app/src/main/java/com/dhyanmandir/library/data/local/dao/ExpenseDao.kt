package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dhyanmandir.library.data.local.entity.Expense
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses ORDER BY expense_date DESC, id DESC")
    fun observeAll(): Flow<List<Expense>>

    @Insert
    suspend fun insert(expense: Expense): Long

    /** Update an existing expense in place (row id is kept, so Sheets sync overwrites it). */
    @Update
    suspend fun update(expense: Expense): Int

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): Expense?

    @Query(
        """
        SELECT * FROM expenses
        WHERE (:title IS NULL OR title LIKE '%' || :title || '%')
          AND (:mode IS NULL OR payment_mode = :mode)
          AND (:minAmount IS NULL OR amount >= :minAmount)
          AND (:maxAmount IS NULL OR amount <= :maxAmount)
          AND (:fromDate IS NULL OR expense_date >= :fromDate)
          AND (:toDate IS NULL OR expense_date <= :toDate)
          AND (:month IS NULL OR substr(expense_date,1,7) = :month)
          AND (:year IS NULL OR substr(expense_date,1,4) = :year)
        ORDER BY expense_date DESC, id DESC
        """
    )
    fun search(
        title: String? = null,
        mode: String? = null,
        minAmount: Double? = null,
        maxAmount: Double? = null,
        fromDate: String? = null,
        toDate: String? = null,
        month: String? = null,
        year: String? = null
    ): Flow<List<Expense>>

    @Query("SELECT SUM(amount) FROM expenses WHERE (:fromDate IS NULL OR expense_date >= :fromDate) AND (:toDate IS NULL OR expense_date <= :toDate) AND (:month IS NULL OR substr(expense_date,1,7) = :month) AND (:year IS NULL OR substr(expense_date,1,4) = :year)")
    fun sumAmounts(
        fromDate: String? = null,
        toDate: String? = null,
        month: String? = null,
        year: String? = null
    ): Flow<Double?>

    @Query("SELECT SUM(amount) FROM expenses WHERE substr(expense_date,1,7) = :month")
    fun sumForMonth(month: String): Flow<Double?>

    @Query("SELECT SUM(amount) FROM expenses")
    fun observeTotal(): Flow<Double?>

    @Query("SELECT * FROM expenses")
    suspend fun getAllOnce(): List<Expense>

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
