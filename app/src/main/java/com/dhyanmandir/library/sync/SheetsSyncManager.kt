package com.dhyanmandir.library.sync

import android.content.Context
import com.dhyanmandir.library.ServiceLocator
import com.dhyanmandir.library.data.repository.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Orchestrates the two-way Google Sheets sync.
 *
 *  - Backup (push): writes a full snapshot of all four tables into their tabs.
 *  - Restore (pull): reads every tab back and replaces the local Room data.
 *
 * Designed to be offline-first: sync is optional, runs off the main thread, and any
 * failure is recorded on the credential store so the Dashboard can surface it without
 * ever blocking the local UI.
 */
class SheetsSyncManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val locator: ServiceLocator
        get() = (appContext as ServiceLocator.Provider).serviceLocator

    private val credentials: SheetsCredentialStore get() = locator.credentialStore
    private val repository: LibraryRepository get() = locator.repository

    private val auth: SheetsAuth by lazy {
        SheetsAuth(
            clientEmailProvider = { credentials.clientEmail },
            privateKeyProvider = { credentials.privateKey }
        )
    }

    private val client: SheetsApiClient by lazy {
        SheetsApiClient(
            auth = auth,
            spreadsheetIdProvider = { credentials.spreadsheetId }
        )
    }

    val isConfigured: Boolean get() = credentials.isConfigured

    /** Kick off a background backup if credentials exist; safe to call on startup. */
    fun autoBackupIfConfigured() {
        if (!isConfigured) return
        scope.launch {
            runCatching { backupNow() }
                .onFailure { error ->
                    // A failed backup on startup is non-fatal - log and carry on.
                    android.util.Log.w("SheetsSync", "Auto-backup failed", error)
                }
        }
    }

    /** Fire-and-forget backup after a local data change (debounced by caller if needed). */
    fun autoBackupAsync() {
        if (!isConfigured) return
        scope.launch { runCatching { backupNow() } }
    }

    /** Synchronous (call from a worker/coroutine) full backup. Throws on failure. */
    @Throws(Exception::class)
    suspend fun backupNow(): BackupResult = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val students = repository.allStudents()
        val payments = repository.allPayments()
        val reminders = repository.allReminders()
        val expenses = repository.allExpenses()
        val profile = repository.getProfile()
        val seatRows = repository.getSeatRows()

        client.ensureSheetsExist(TABS)
        client.writeRange("${TAB_STUDENTS}!A:E", listOf(SheetMappers.studentHeader) + students.map { SheetMappers.studentToRow(it) })
        client.writeRange("${TAB_PAYMENTS}!A:H", listOf(SheetMappers.paymentHeader) + payments.map { SheetMappers.paymentToRow(it) })
        client.writeRange("${TAB_REMINDERS}!A:G", listOf(SheetMappers.reminderHeader) + reminders.map { SheetMappers.reminderToRow(it) })
        client.writeRange("${TAB_EXPENSES}!A:F", listOf(SheetMappers.expenseHeader) + expenses.map { SheetMappers.expenseToRow(it) })
        // Config backup (only when a profile exists; seat rows may be empty).
        val profileRows = listOf(SheetMappers.profileHeader) + (profile?.let { listOf(SheetMappers.profileToRow(it)) } ?: emptyList())
        client.writeRange("${TAB_PROFILE}!A:F", profileRows)
        client.writeRange("${TAB_SEAT_ROWS}!A:F", listOf(SheetMappers.seatRowHeader) + seatRows.map { SheetMappers.seatRowToRow(it) })

        credentials.lastSyncMillis = System.currentTimeMillis()
        credentials.lastSyncError = null
        BackupResult(students.size, payments.size, reminders.size, expenses.size)
    }

    /** Synchronous full restore from the sheet into Room. Throws on failure. */
    @Throws(Exception::class)
    suspend fun restoreNow(): RestoreResult = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val studentRows = dropHeader(client.readRange("${TAB_STUDENTS}!A:E"))
        val paymentRows = dropHeader(client.readRange("${TAB_PAYMENTS}!A:H"))
        val reminderRows = dropHeader(client.readRange("${TAB_REMINDERS}!A:G"))
        val expenseRows = dropHeader(client.readRange("${TAB_EXPENSES}!A:F"))

        val students = studentRows.filter { row -> row.getOrNull(1)?.isNotBlank() == true }
            .map { row -> SheetMappers.rowToStudent(row) }
        val payments = paymentRows.filter { row -> row.getOrNull(1)?.toLongOrNull() != null }
            .map { row -> SheetMappers.rowToPayment(row) }
        val reminders = reminderRows.filter { row -> row.getOrNull(1)?.toLongOrNull() != null }
            .map { row -> SheetMappers.rowToReminder(row) }
        val expenses = expenseRows.filter { row -> row.getOrNull(1)?.isNotBlank() == true }
            .map { row -> SheetMappers.rowToExpense(row) }

        // Config restore (best-effort; only if the tabs were backed up).
        val seatRows = runCatching { dropHeader(client.readRange("${TAB_SEAT_ROWS}!A:F")) }
            .getOrDefault(emptyList())
            .filter { row -> row.getOrNull(1)?.toIntOrNull() != null }
            .map { row -> SheetMappers.rowToSeatRow(row) }
        val profile = runCatching { dropHeader(client.readRange("${TAB_PROFILE}!A:F")) }
            .getOrDefault(emptyList())
            .firstOrNull { row -> row.getOrNull(1)?.isNotBlank() == true }
            ?.let { row -> SheetMappers.rowToProfile(row) }

        repository.replaceAll(students, payments, reminders, expenses)
        if (seatRows.isNotEmpty()) repository.replaceSeatRows(seatRows)
        profile?.let { repository.saveProfile(it) }
        credentials.lastSyncMillis = System.currentTimeMillis()
        credentials.lastSyncError = null
        RestoreResult(students.size, payments.size, reminders.size, expenses.size)
    }

    /** Skips the header row of a sheet read, returning an empty list when only a header exists. */
    private fun dropHeader(rows: List<List<String>>): List<List<String>> =
        if (rows.isEmpty()) emptyList() else rows.subList(1, rows.size)

    fun recordError(message: String) {
        credentials.lastSyncError = message
    }

    private fun List<String>.str(i: Int): String = getOrNull(i)?.trim().orEmpty()

    companion object {
        const val TAB_STUDENTS = "students"
        const val TAB_PAYMENTS = "payments"
        const val TAB_REMINDERS = "reminders"
        const val TAB_EXPENSES = "expenses"
        const val TAB_PROFILE = "library_profile"
        const val TAB_SEAT_ROWS = "seat_rows"
        val TABS = listOf(TAB_STUDENTS, TAB_PAYMENTS, TAB_REMINDERS, TAB_EXPENSES, TAB_PROFILE, TAB_SEAT_ROWS)
    }
}

data class BackupResult(val students: Int, val payments: Int, val reminders: Int, val expenses: Int)
data class RestoreResult(val students: Int, val payments: Int, val reminders: Int, val expenses: Int)
