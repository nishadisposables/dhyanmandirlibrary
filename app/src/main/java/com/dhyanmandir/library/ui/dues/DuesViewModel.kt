package com.dhyanmandir.library.ui.dues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.dhyanmandir.library.data.local.dao.DueStudentRow
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import com.dhyanmandir.library.util.WhatsAppHelper
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Dialog state for postponing a dues reminder. */
data class PostponeDialog(
    val row: DueStudentRow,
    val newDate: String = DateUtils.plusOneMonth(DateUtils.todayIso()),
    val remarks: String = ""
)

/** Dialog state for capturing a WhatsApp reply/notes for a student. */
data class ReplyDialog(
    val studentId: Long,
    val studentName: String,
    val existing: String = "",
    val draft: String = ""
)

/** Dialog state for editing a student's dues (their most recent payment). */
data class DuesEditDialogState(
    val studentId: Long,
    val studentName: String,
    val original: Payment,
    val amount: String,
    val mode: PaymentMode,
    val fromDate: String,
    val toDate: String,
    val fromTime: String = "00:00",
    val toTime: String = "23:59",
    val remarks: String
)

/** Dialog state for the quick "paid up to" date tweak. */
data class DuesPaidUpToState(
    val studentId: Long,
    val studentName: String,
    val original: Payment,
    val paidUpTo: String
)

data class DuesUiState(
    val postpone: PostponeDialog? = null,
    val reply: ReplyDialog? = null,
    val message: String? = null,
    val duesEdit: DuesEditDialogState? = null,
    val paidUpTo: DuesPaidUpToState? = null
)

class DuesViewModel(
    private val repository: LibraryRepository,
    private val driveManager: LocalBackupManager,
    private val sheetsSyncManager: SheetsSyncManager
) : ViewModel() {

    /** Current library profile (name/upi/template) for rendering dues messages. */
    val profile: StateFlow<com.dhyanmandir.library.data.local.entity.LibraryProfile> =
        repository.observeProfile()
            .map { it ?: com.dhyanmandir.library.data.local.entity.LibraryProfile() }
            .stateIn(
                viewModelScope, SharingStarted.WhileSubscribed(5_000),
                com.dhyanmandir.library.data.local.entity.LibraryProfile()
            )

    val dueStudents: StateFlow<List<DueStudentRow>> =
        repository.observeDueStudents(DateUtils.todayIso())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(DuesUiState())
    val uiState: StateFlow<DuesUiState> = _uiState

    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }

    private fun triggerSync() {
        viewModelScope.launch {
            try {
                driveManager.backupNow { success, message ->
                    if (!success) { }
                }
                sheetsSyncManager.autoBackupIfConfigured()
            } catch (e: Exception) { }
        }
    }

    fun markPaid(row: DueStudentRow) {
        viewModelScope.launch {
            // Marking dues as paid only flips the reminder status to Paid.
            // It must NOT create a new Payment row - doing so duplicated payments
            // and corrupted the ledger / synced Sheets rows.
            repository.markDuesPaid(row.student.id, DateUtils.todayIso())
            triggerSync()
            _uiState.value = _uiState.value.copy(message = "${row.student.name} marked as paid")
        }
    }

    fun openPostpone(row: DueStudentRow) {
        _uiState.value = _uiState.value.copy(postpone = PostponeDialog(row))
    }

    fun onPostponeDate(v: String) {
        _uiState.value.postpone?.let {
            _uiState.value = _uiState.value.copy(postpone = it.copy(newDate = v))
        }
    }

    fun onPostponeRemarks(v: String) {
        _uiState.value.postpone?.let {
            _uiState.value = _uiState.value.copy(postpone = it.copy(remarks = v))
        }
    }

    fun dismissPostpone() { _uiState.value = _uiState.value.copy(postpone = null) }

    fun confirmPostpone() {
        val d = _uiState.value.postpone ?: return
        viewModelScope.launch {
            repository.postponeDues(
                studentId = d.row.student.id,
                originalDueDate = d.row.lastTo ?: DateUtils.todayIso(),
                newDate = d.newDate,
                remarks = d.remarks.trim().ifBlank { null }
            )
            _uiState.value = _uiState.value.copy(
                postpone = null,
                message = "Postponed to ${DateUtils.display(d.newDate)}"
            )
        }
    }

    /** Store a WhatsApp reply captured after messaging the student. */
    fun openReply(row: DueStudentRow) {
        _uiState.value = _uiState.value.copy(reply = ReplyDialog(row.student.id, row.student.name))
    }

    fun onReplyDraft(v: String) {
        _uiState.value.reply?.let {
            _uiState.value = _uiState.value.copy(reply = it.copy(draft = v))
        }
    }

    fun dismissReply() { _uiState.value = _uiState.value.copy(reply = null) }

    fun saveReply() {
        val r = _uiState.value.reply ?: return
        if (r.draft.isBlank()) { dismissReply(); return }
        viewModelScope.launch {
            repository.saveWhatsAppReply(r.studentId, r.draft.trim())
            _uiState.value = _uiState.value.copy(reply = null, message = "Reply saved")
        }
    }

    /** Build the WhatsApp dues message for a student, rendering the owner's template. */
    fun buildDuesMessage(
        row: DueStudentRow,
        profile: com.dhyanmandir.library.data.local.entity.LibraryProfile
    ): String {
        val days = DateUtils.daysOverdue(row.lastTo ?: DateUtils.todayIso())
        return com.dhyanmandir.library.util.WhatsAppHelper.renderTemplate(
            profile.whatsappDuesTemplate, row.student, profile, row.lastTo, days
        )
    }

    /**
     * Generate the UPI payment QR for [amount] and return a shareable content-URI string
     * (or null when the upiId is unset / generation failed). Used to send via WhatsApp.
     */
    fun buildPaymentQrUri(
        context: android.content.Context,
        profile: com.dhyanmandir.library.data.local.entity.LibraryProfile,
        amount: Double
    ): String? {
        if (profile.upiId.isBlank()) return null
        val payload = com.dhyanmandir.library.util.QrCodeGenerator.upiPayload(
            profile.upiId, profile.name, amount, "Library seat fee"
        )
        return com.dhyanmandir.library.util.QrCodeGenerator.writeShareableQr(context, payload)
    }

    /**
     * Generate the UPI payment QR and send it via WhatsApp to the student,
     * along with the dues message rendered from the profile template.
     */
    fun sendQr(context: Context, row: DueStudentRow, amount: Double) {
        val uri = buildPaymentQrUri(context, profile.value, amount)
        uri?.let {
            val message = buildDuesMessage(row, profile.value)
            val host = WhatsAppHelper.hostNumber(profile.value)
            WhatsAppHelper.openDuesChat(context, row.student, message, host)
        }
    }

    // ---- Editing dues ----

    /**
     * Open the full dues editor for [row]. It edits the student's most recent
     * payment (the one that carries the "paid up to" date).
     */
    fun openDuesEdit(row: DueStudentRow) {
        viewModelScope.launch {
            val payment = repository.latestPaymentForStudent(row.student.id)
            if (payment == null) {
                _uiState.value = _uiState.value.copy(
                    message = "No payment recorded for ${row.student.name}"
                )
                return@launch
            }
            _uiState.value = _uiState.value.copy(
                duesEdit = DuesEditDialogState(
                    studentId = row.student.id,
                    studentName = row.student.name,
                    original = payment,
                    amount = payment.amount.toString(),
                    mode = payment.paymentMode,
                    fromDate = payment.fromDate,
                    toDate = payment.toDate,
                    fromTime = payment.fromTime,
                    toTime = payment.toTime,
                    remarks = payment.remarks.orEmpty()
                )
            )
        }
    }

    fun onDuesEditAmount(v: String) = duesEdit { it.copy(amount = v.filter { c -> c.isDigit() || c == '.' }) }
    fun onDuesEditMode(m: PaymentMode) = duesEdit { it.copy(mode = m) }
    fun onDuesEditFromDate(v: String) = duesEdit { it.copy(fromDate = v) }
    fun onDuesEditToDate(v: String) = duesEdit { it.copy(toDate = v) }
    fun onDuesEditFromTime(v: String) = duesEdit { it.copy(fromTime = v) }
    fun onDuesEditToTime(v: String) = duesEdit { it.copy(toTime = v) }
    fun onDuesEditRemarks(v: String) = duesEdit { it.copy(remarks = v) }

    private fun duesEdit(transform: (DuesEditDialogState) -> DuesEditDialogState) {
        val current = _uiState.value.duesEdit ?: return
        _uiState.value = _uiState.value.copy(duesEdit = transform(current))
    }

    fun dismissDuesEdit() { _uiState.value = _uiState.value.copy(duesEdit = null) }

    /** Persist the edited dues entry, keeping its original row id. */
    fun saveDuesEdit() {
        val d = _uiState.value.duesEdit ?: return
        val amountValue = d.amount.toDoubleOrNull()
        if (amountValue == null || amountValue <= 0) {
            _uiState.value = _uiState.value.copy(message = "Enter a valid amount")
            return
        }
        viewModelScope.launch {
            val updated = d.original.copy(
                amount = amountValue,
                paymentMode = d.mode,
                fromDate = d.fromDate,
                toDate = d.toDate,
                fromTime = d.fromTime,
                toTime = d.toTime,
                paymentTimestamp = System.currentTimeMillis(),
                remarks = d.remarks.trim().ifBlank { null }
            )
            if (!repository.updatePayment(updated)) {
                _uiState.value = _uiState.value.copy(message = "Could not update dues")
                return@launch
            }
            triggerSync()
            _uiState.value = _uiState.value.copy(duesEdit = null, message = "Dues updated")
        }
    }

    /**
     * Open the quick "paid up to" editor for [row]. It only changes the end date of
     * the payment that currently carries the latest "paid up to" date, which is how
     * a student gets marked as cleared (or pushed back into dues).
     */
    fun openPaidUpTo(row: DueStudentRow) {
        viewModelScope.launch {
            val payment = repository.latestPaymentForStudent(row.student.id)
            if (payment == null) {
                _uiState.value = _uiState.value.copy(
                    message = "No payment recorded for ${row.student.name}"
                )
                return@launch
            }
            _uiState.value = _uiState.value.copy(
                paidUpTo = DuesPaidUpToState(
                    studentId = row.student.id,
                    studentName = row.student.name,
                    original = payment,
                    paidUpTo = payment.toDate
                )
            )
        }
    }

    fun onPaidUpTo(v: String) {
        _uiState.value.paidUpTo?.let {
            _uiState.value = _uiState.value.copy(paidUpTo = it.copy(paidUpTo = v))
        }
    }

    fun dismissPaidUpTo() { _uiState.value = _uiState.value.copy(paidUpTo = null) }

    /** Save the new "paid up to" date onto the student's latest payment. */
    fun savePaidUpTo() {
        val d = _uiState.value.paidUpTo ?: return
        if (d.paidUpTo.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "Pick a valid date")
            return
        }
        viewModelScope.launch {
            val updated = d.original.copy(toDate = d.paidUpTo)
            if (!repository.updatePayment(updated)) {
                _uiState.value = _uiState.value.copy(message = "Could not update paid up to date")
                return@launch
            }
            _uiState.value = _uiState.value.copy(paidUpTo = null, message = "Paid up to updated")
        }
    }
}
