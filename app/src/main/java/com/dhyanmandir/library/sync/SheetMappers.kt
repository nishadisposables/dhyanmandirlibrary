package com.dhyanmandir.library.sync

import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.data.local.entity.Reminder
import com.dhyanmandir.library.data.local.entity.ReminderStatus
import com.dhyanmandir.library.data.local.entity.Student

/**
 * Converts Room entities to/from plain-string sheet rows so the sync layer stays
 * independent of Room internals. Column order here must match the headers written
 * by [SheetsSyncManager].
 */
object SheetMappers {

    val studentHeader = listOf("id", "name", "phone", "seat_number", "monthlyFee")
    val paymentHeader =
        listOf("id", "student_id", "amount", "payment_mode", "from_date", "to_date", "payment_timestamp", "remarks")
    val reminderHeader =
        listOf("id", "student_id", "original_due_date", "postponed_date", "remarks", "status", "whatsapp_reply")
    val expenseHeader =
        listOf("id", "title", "amount", "payment_mode", "expense_date", "remarks")
    val profileHeader =
        listOf("id", "name", "address", "phone", "upiId", "whatsappDuesTemplate")
    val seatRowHeader =
        listOf("id", "rowIndex", "rowLabel", "seatCount", "startNumber", "endNumber")

    fun profileToRow(p: com.dhyanmandir.library.data.local.entity.LibraryProfile) = listOf(
        p.id.toString(), p.name, p.address, p.phone, p.upiId, p.whatsappDuesTemplate
    )

    fun rowToProfile(r: List<String>) = com.dhyanmandir.library.data.local.entity.LibraryProfile(
        id = r.num(0).toInt().let { if (it == 0) 1 else it },
        name = r.str(1),
        address = r.str(2),
        phone = r.str(3),
        upiId = r.str(4),
        whatsappDuesTemplate = r.str(5)
    )

    fun seatRowToRow(s: com.dhyanmandir.library.data.local.entity.SeatRow) = listOf(
        s.id.toString(), s.rowIndex.toString(), s.rowLabel ?: "",
        s.seatCount.toString(), s.startNumber.toString(), s.endNumber.toString()
    )

    fun rowToSeatRow(r: List<String>) = com.dhyanmandir.library.data.local.entity.SeatRow(
        id = r.num(0),
        rowIndex = r.num(1).toInt(),
        rowLabel = r.strOrNull(2),
        seatCount = r.num(3).toInt(),
        startNumber = r.num(4).toInt(),
        endNumber = r.num(5).toInt()
    )

    fun studentToRow(s: Student) =
        listOf(s.id.toString(), s.name, s.phone ?: "", s.seatNumber ?: "", s.monthlyFee.toString())

    fun rowToStudent(r: List<String>) = Student(
        id = r.num(0),
        name = r.str(1),
        phone = r.strOrNull(2),
        seatNumber = r.strOrNull(3),
        monthlyFee = r.numDouble(4).let { if (it > 0) it else Student.DEFAULT_MONTHLY_FEE }
    )

    fun paymentToRow(p: Payment) = listOf(
        p.id.toString(), p.studentId.toString(), p.amount.toString(), p.paymentMode.name,
        p.fromDate, p.toDate, p.paymentTimestamp.toString(), p.remarks ?: ""
    )

    fun rowToPayment(r: List<String>) = Payment(
        id = r.num(0),
        studentId = r.num(1),
        amount = r.numDouble(2),
        paymentMode = r.mode(3),
        fromDate = r.str(4),
        toDate = r.str(5),
        paymentTimestamp = r.num(6),
        remarks = r.strOrNull(7)
    )

    fun reminderToRow(rem: Reminder) = listOf(
        rem.id.toString(), rem.studentId.toString(), rem.originalDueDate, rem.postponedDate ?: "",
        rem.remarks ?: "", rem.status.name, rem.whatsappReply ?: ""
    )

    fun rowToReminder(r: List<String>) = Reminder(
        id = r.num(0),
        studentId = r.num(1),
        originalDueDate = r.str(2),
        postponedDate = r.strOrNull(3),
        remarks = r.strOrNull(4),
        status = r.status(5),
        whatsappReply = r.strOrNull(6)
    )

    fun expenseToRow(e: Expense) = listOf(
        e.id.toString(), e.title, e.amount.toString(), e.paymentMode.name, e.expenseDate, e.remarks ?: ""
    )

    fun rowToExpense(r: List<String>) = Expense(
        id = r.num(0),
        title = r.str(1),
        amount = r.numDouble(2),
        paymentMode = r.mode(3),
        expenseDate = r.str(4),
        remarks = r.strOrNull(5)
    )

    private fun List<String>.str(i: Int): String = this.getOrNull(i)?.trim().orEmpty()
    private fun List<String>.strOrNull(i: Int): String? = this.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() }
    private fun List<String>.num(i: Int): Long = this.getOrNull(i)?.trim()?.toLongOrNull() ?: 0L
    private fun List<String>.numDouble(i: Int): Double = this.getOrNull(i)?.trim()?.toDoubleOrNull() ?: 0.0
    private fun List<String>.mode(i: Int): PaymentMode =
        runCatching { PaymentMode.valueOf(this.str(i)) }.getOrDefault(PaymentMode.Cash)

    private fun List<String>.status(i: Int): ReminderStatus =
        runCatching { ReminderStatus.valueOf(this.str(i)) }.getOrDefault(ReminderStatus.Pending)
}
