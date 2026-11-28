package com.dhyanmandir.library.data.repository

import com.dhyanmandir.library.data.local.LibraryDatabase
import com.dhyanmandir.library.data.local.dao.DueStudentRow
import com.dhyanmandir.library.data.local.dao.PaymentWithStudent
import com.dhyanmandir.library.data.local.dao.SeatRevenueRow
import com.dhyanmandir.library.data.local.dao.StudentWithPaidTo
import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.local.entity.LibrarySettings
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.data.local.entity.Reminder
import com.dhyanmandir.library.data.local.entity.ReminderStatus
import com.dhyanmandir.library.data.local.entity.SeatRow
import com.dhyanmandir.library.data.local.entity.Student
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/**
 * Single entry point for data access. UI (ViewModels) and the Google Sheets sync
 * layer both go through this class so the Room schema is touched in one place.
 */
class LibraryRepository(private val db: LibraryDatabase) {

    private val studentDao = db.studentDao()
    private val paymentDao = db.paymentDao()
    private val reminderDao = db.reminderDao()
    private val expenseDao = db.expenseDao()
    private val profileDao = db.libraryProfileDao()
    private val seatRowDao = db.seatRowDao()
    private val seatDao = db.seatDao()

    // ---- Library profile ----
    fun observeProfile(): Flow<LibraryProfile?> = profileDao.observe()
    suspend fun getProfile(): LibraryProfile? = profileDao.get()
    suspend fun saveProfile(profile: LibraryProfile) = profileDao.upsert(profile)

    // ---- Library settings ----
    suspend fun getSettings(): LibrarySettings? = profileDao.getSettings()
    suspend fun saveSettings(settings: LibrarySettings) = profileDao.upsertSettings(settings)

    // ---- Seat layout ----
    fun observeSeatRows(): Flow<List<SeatRow>> = seatRowDao.observeAll()
    suspend fun getSeatRows(): List<SeatRow> = seatRowDao.getAll()
    suspend fun upsertSeatRow(row: SeatRow): Long = seatRowDao.upsert(row)
    suspend fun deleteSeatRow(id: Long) = seatRowDao.delete(id)

    /** Replace the entire seat layout (used by the Settings editor's Save action). */
    suspend fun replaceSeatRows(rows: List<SeatRow>) {
        db.withTransaction {
            seatRowDao.deleteAll()
            rows.forEach { seatRowDao.upsert(it) }
        }
    }

    /** Move a student to [seatNumber]; payment history is preserved. */
    suspend fun isSeatTaken(seatNumber: Int): Boolean {
        val seatStr = seatNumber.toString()
        return studentDao.observeAll().firstOrNull { list -> list.any { it.seatNumber != null && it.seatNumber == seatStr } } != null
    }

    /** Delete a student permanently. */
    suspend fun deleteStudent(student: Student) = studentDao.delete(student)

    suspend fun shiftSeat(studentId: Long, seatNumber: Int) =
        studentDao.updateSeat(studentId, seatNumber.toString())

    suspend fun updateStudent(student: Student) = studentDao.update(student)

    // ---- Seat projections ----
    /** Trigger re-query of seat paid-to status after payment updates. */
    private val _paymentsChanged = MutableStateFlow(Unit)
    fun observePaymentsChanged() = _paymentsChanged
    fun observeStudentsWithPaidTo(): Flow<List<StudentWithPaidTo>> {
        // Combine with payments changed trigger so Room re-queries after payment updates
        return combine(_paymentsChanged, seatDao.observeStudentsWithPaidTo()) { _, students -> students }
    }

    fun observeSeatRevenue(month: String?, year: String?, search: String? = null): Flow<List<SeatRevenueRow>> =
        seatDao.observeSeatRevenue(month, year, search)

    // ---- Students ----
    fun observeStudents(): Flow<List<Student>> = studentDao.observeAll()
    fun searchStudents(query: String): Flow<List<Student>> = studentDao.search(query)
    fun observeStudentCount(): Flow<Int> = studentDao.observeCount()
    suspend fun getStudent(id: Long): Student? = studentDao.getById(id)
    suspend fun getStudentByName(name: String): Student? = studentDao.getByName(name)
    suspend fun insertStudent(student: Student): Long = studentDao.insert(student)
    suspend fun allStudents(): List<Student> = studentDao.getAllOnce()

    // ---- Payments ----
    fun observePayments(): Flow<List<Payment>> = paymentDao.observeAll()
    fun observePaymentsForStudent(studentId: Long): Flow<List<Payment>> =
        paymentDao.observeForStudent(studentId)

    suspend fun paymentsForStudentOnce(studentId: Long): List<Payment> =
        paymentDao.getForStudentOnce(studentId)

    suspend fun insertPayment(payment: Payment): Long {
        val id = paymentDao.insert(payment)
        _paymentsChanged.value = Unit
        return id
    }

    /** Fetch a single payment by its row id. */
    suspend fun getPayment(id: Long): Payment? = paymentDao.getById(id)

    /**
     * Update an existing payment. The row id is preserved so the Google Sheets
     * backup overwrites the same row instead of creating a duplicate.
     */
    suspend fun updatePayment(payment: Payment): Boolean {
        val result = paymentDao.update(payment) > 0
        _paymentsChanged.value = Unit
        return result
    }

    /** Delete a single payment by ID. */
    suspend fun deletePayment(id: Long) {
        paymentDao.deleteById(id)
        _paymentsChanged.value = Unit
    }

    /** The payment covering the longest period for a student - drives "paid up to". */
    suspend fun latestPaymentForStudent(studentId: Long): Payment? =
        paymentDao.getLatestForStudent(studentId)

    /** All payments with the student's name attached, newest first. */
    fun observePaymentsWithStudent(): Flow<List<PaymentWithStudent>> =
        paymentDao.observeAllWithStudent()
    fun searchPayments(
        studentName: String? = null,
        mode: String? = null,
        minAmount: Double? = null,
        maxAmount: Double? = null,
        fromDate: String? = null,
        toDate: String? = null,
        month: String? = null,
        year: String? = null
    ): Flow<List<Payment>> = paymentDao.search(
        studentName, mode, minAmount, maxAmount, fromDate, toDate, month, year
    )

    fun sumPayments(
        fromDate: String? = null, toDate: String? = null, month: String? = null, year: String? = null
    ): Flow<Double?> = paymentDao.sumAmounts(fromDate, toDate, month, year)

    fun sumPaymentsForMonth(month: String): Flow<Double?> = paymentDao.sumForMonth(month)
    fun observeTotalIncome(): Flow<Double?> = paymentDao.observeTotal()
    suspend fun allPayments(): List<Payment> = paymentDao.getAllOnce()

    // ---- Expenses ----
    fun observeExpenses(): Flow<List<Expense>> = expenseDao.observeAll()
    suspend fun insertExpense(expense: Expense): Long = expenseDao.insert(expense)

    /** Fetch a single expense by its row id. */
    suspend fun getExpense(id: Long): Expense? = expenseDao.getById(id)

    /** Update an existing expense, keeping its row id (so Sheets sync overwrites it). */
    suspend fun updateExpense(expense: Expense): Boolean = expenseDao.update(expense) > 0
    fun searchExpenses(
        title: String? = null,
        mode: String? = null,
        minAmount: Double? = null,
        maxAmount: Double? = null,
        fromDate: String? = null,
        toDate: String? = null,
        month: String? = null,
        year: String? = null
    ): Flow<List<Expense>> = expenseDao.search(
        title, mode, minAmount, maxAmount, fromDate, toDate, month, year
    )

    fun sumExpenses(
        fromDate: String? = null, toDate: String? = null, month: String? = null, year: String? = null
    ): Flow<Double?> = expenseDao.sumAmounts(fromDate, toDate, month, year)

    fun sumExpensesForMonth(month: String): Flow<Double?> = expenseDao.sumForMonth(month)
    fun observeTotalExpense(): Flow<Double?> = expenseDao.observeTotal()
    suspend fun allExpenses(): List<Expense> = expenseDao.getAllOnce()

    // ---- Reminders / Dues ----
    fun observeDueStudents(today: String): Flow<List<DueStudentRow>> =
        reminderDao.observeDueStudents(today)

    fun observeDueCount(today: String): Flow<Int> = reminderDao.observeDueCount(today)
    fun observeReminders(): Flow<List<Reminder>> = reminderDao.observeAll()
    suspend fun latestReminder(studentId: Long): Reminder? = reminderDao.getLatestForStudent(studentId)
    suspend fun insertReminder(reminder: Reminder): Long = reminderDao.insert(reminder)
    suspend fun updateReminder(reminder: Reminder) = reminderDao.update(reminder)

    /** Fetch a single reminder by its row id. */
    suspend fun getReminder(id: Long): Reminder? = reminderDao.getById(id)
    suspend fun allReminders(): List<Reminder> = reminderDao.getAllOnce()

    /** Mark a student's dues as cleared by recording a Paid reminder. */
    suspend fun markDuesPaid(studentId: Long, today: String) {
        val existing = reminderDao.getLatestForStudent(studentId)
        if (existing != null) {
            reminderDao.update(existing.copy(status = ReminderStatus.Paid, postponedDate = null))
        } else {
            reminderDao.insert(
                Reminder(studentId = studentId, originalDueDate = today, status = ReminderStatus.Paid)
            )
        }
    }

    /** Postpone a dues reminder to a new date with optional remarks. */
    suspend fun postponeDues(studentId: Long, originalDueDate: String, newDate: String, remarks: String?) {
        val existing = reminderDao.getLatestForStudent(studentId)
        if (existing != null) {
            reminderDao.update(
                existing.copy(
                    postponedDate = newDate,
                    remarks = remarks ?: existing.remarks,
                    status = ReminderStatus.Postponed
                )
            )
        } else {
            reminderDao.insert(
                Reminder(
                    studentId = studentId,
                    originalDueDate = originalDueDate,
                    postponedDate = newDate,
                    remarks = remarks,
                    status = ReminderStatus.Postponed
                )
            )
        }
    }

    /** Store a WhatsApp reply/note against the student's latest reminder. */
    suspend fun saveWhatsAppReply(studentId: Long, reply: String) {
        val existing = reminderDao.getLatestForStudent(studentId)
        if (existing != null) {
            reminderDao.update(existing.copy(whatsappReply = reply))
        } else {
            reminderDao.insert(
                Reminder(studentId = studentId, originalDueDate = "", whatsappReply = reply)
            )
        }
    }

    // ---- Full restore (used by Google Sheets pull) ----
    suspend fun replaceAll(
        students: List<Student>,
        payments: List<Payment>,
        reminders: List<Reminder>,
        expenses: List<Expense>
    ) {
        db.withTransaction {
            reminderDao.deleteAll()
            paymentDao.deleteAll()
            expenseDao.deleteAll()
            studentDao.deleteAll()
            students.forEach { studentDao.insert(it) }
            payments.forEach { paymentDao.insert(it) }
            reminders.forEach { reminderDao.insert(it) }
            expenses.forEach { expenseDao.insert(it) }
        }
    }
}


