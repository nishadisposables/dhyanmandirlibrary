package com.dhyanmandir.library.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import com.dhyanmandir.library.data.local.dao.PaymentWithStudent
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.data.local.entity.Student
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * A payment being modified. [original] keeps the untouched row so the update writes
 * back to the same row id (and therefore the same synced Google Sheets row).
 */
data class PaymentEditDraft(
    val original: Payment,
    val studentName: String,
    val amount: String,
    val mode: PaymentMode,
    val fromDate: String,
    val toDate: String,
    val remarks: String
)

data class PaymentUiState(
    val searchQuery: String = "",
    val suggestions: List<Student> = emptyList(),
    val selectedStudent: Student? = null,
    val selectedHistory: List<Payment> = emptyList(),
    val amount: String = "",
    val mode: PaymentMode = PaymentMode.Cash,
    val fromDate: String = DateUtils.todayIso(),
    val toDate: String = DateUtils.plusOneMonth(DateUtils.todayIso()),
    val remarks: String = "",
    val isNewStudent: Boolean = false,
    val newStudentName: String = "",
    val newStudentPhone: String = "",
    val newStudentSeat: String = "",
    val saved: Boolean = false,
    val message: String? = null,
    val edit: PaymentEditDraft? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentViewModel(
    private val repository: LibraryRepository,
    private val driveManager: LocalBackupManager,
    private val sheetsSyncManager: SheetsSyncManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState

    private val searchQuery = MutableStateFlow("")

    /** Recent payments (newest first) so a wrongly entered row can be edited later. */
    val recentPayments: StateFlow<List<PaymentWithStudent>> =
        repository.observePaymentsWithStudent()
            .map { it.take(50) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            searchQuery.flatMapLatest { q ->
                if (q.isBlank()) repository.observeStudents() else repository.searchStudents(q)
            }.collect { list ->
                _uiState.value = _uiState.value.copy(suggestions = list.take(8))
            }
        }
    }
    fun onSearchChange(q: String) {
        searchQuery.value = q
        _uiState.value = _uiState.value.copy(searchQuery = q)
        val exact = _uiState.value.suggestions.any { it.name.equals(q, ignoreCase = true) }
        _uiState.value = _uiState.value.copy(
            isNewStudent = q.isNotBlank() && !exact && _uiState.value.selectedStudent == null
        )
    }

    fun selectStudent(student: Student) {
        _uiState.value = _uiState.value.copy(
            selectedStudent = student,
            isNewStudent = false,
            newStudentName = student.name
        )
        viewModelScope.launch {
            val history = repository.paymentsForStudentOnce(student.id)
            _uiState.value = _uiState.value.copy(selectedHistory = history)
        }
    }

    fun enableNewStudent(name: String) {
        _uiState.value = _uiState.value.copy(
            isNewStudent = true,
            selectedStudent = null,
            newStudentName = name.ifBlank { _uiState.value.searchQuery }
        )
    }

    fun onAmount(v: String) { _uiState.value = _uiState.value.copy(amount = v.filter { it.isDigit() || it == '.' }) }
    fun onMode(m: PaymentMode) { _uiState.value = _uiState.value.copy(mode = m) }
    fun onFromDate(v: String) { _uiState.value = _uiState.value.copy(fromDate = v) }
    fun onToDate(v: String) { _uiState.value = _uiState.value.copy(toDate = v) }
    fun onRemarks(v: String) { _uiState.value = _uiState.value.copy(remarks = v) }
    fun onNewName(v: String) { _uiState.value = _uiState.value.copy(newStudentName = v) }
    fun onNewPhone(v: String) { _uiState.value = _uiState.value.copy(newStudentPhone = v) }
    fun onNewSeat(v: String) { _uiState.value = _uiState.value.copy(newStudentSeat = v) }
    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null, saved = false) }

    fun save() {
        viewModelScope.launch {
            val s = _uiState.value
            val amountValue = s.amount.toDoubleOrNull()
            if (amountValue == null || amountValue <= 0) {
                _uiState.value = s.copy(message = "Enter a valid amount")
                return@launch
            }
            val studentId = when {
                s.selectedStudent != null -> s.selectedStudent.id
                s.isNewStudent && s.newStudentName.isNotBlank() -> {
                    val seatStr = s.newStudentSeat.trim().ifBlank { null }
                    val seatNum = seatStr?.toIntOrNull()
                    if (seatNum != null && repository.isSeatTaken(seatNum)) {
                        _uiState.value = s.copy(message = "Seat $seatNum is already allocated to another student")
                        return@launch
                    }
                    repository.insertStudent(
                        Student(
                            name = s.newStudentName.trim(),
                            phone = s.newStudentPhone.trim().ifBlank { null },
                            seatNumber = seatStr
                        )
                    )
                }
                else -> {
                    _uiState.value = s.copy(message = "Select or add a student")
                    return@launch
                }
            }
            repository.insertPayment(
                Payment(
                    studentId = studentId,
                    amount = amountValue,
                    paymentMode = s.mode,
                    fromDate = s.fromDate,
                    toDate = s.toDate,
                    paymentTimestamp = System.currentTimeMillis(),
                    remarks = s.remarks.trim().ifBlank { null }
                )
            )
            _uiState.value = _uiState.value.copy(
                saved = true,
                message = "Payment saved",
                amount = "",
                remarks = "",
                selectedStudent = null,
                selectedHistory = emptyList(),
                searchQuery = "",
                isNewStudent = false,
                newStudentName = "",
                newStudentPhone = "",
                newStudentSeat = ""
            )
            searchQuery.value = ""
            // Push the new payment/student up to Google Sheets (no-op until configured)
            triggerSync()
        }
    }

    // ---- Editing an existing payment ----

    /** Open the edit sheet for [row]; the draft is pre-filled from the stored row. */
    fun openEdit(row: PaymentWithStudent) {
        openEditPayment(row.payment, row.studentName)
    }

    /** Open the edit sheet for [payment] belonging to [studentName]. */
    fun openEditPayment(payment: Payment, studentName: String) {
        _uiState.value = _uiState.value.copy(
            edit = PaymentEditDraft(
                original = payment,
                studentName = studentName,
                amount = payment.amount.toString(),
                mode = payment.paymentMode,
                fromDate = payment.fromDate,
                toDate = payment.toDate,
                remarks = payment.remarks.orEmpty()
            )
        )
    }

    fun onEditAmount(v: String) = editDraft { it.copy(amount = v.filter { c -> c.isDigit() || c == '.' }) }
    fun onEditMode(m: PaymentMode) = editDraft { it.copy(mode = m) }
    fun onEditFromDate(v: String) = editDraft { it.copy(fromDate = v) }
    fun onEditToDate(v: String) = editDraft { it.copy(toDate = v) }
    fun onEditRemarks(v: String) = editDraft { it.copy(remarks = v) }

    /** Apply [transform] to the open edit draft (no-op when no draft is open). */
    private fun editDraft(transform: (PaymentEditDraft) -> PaymentEditDraft) {
        val current = _uiState.value.edit ?: return
        _uiState.value = _uiState.value.copy(edit = transform(current))
    }

    private fun triggerSync() {
        viewModelScope.launch {
            try {
                driveManager.backupNow { success, message ->
                    if (!success) {
                        // ignore for auto-sync
                    }
                }
                // Also attempt Sheets sync if configured (safe no-op when not configured)
                sheetsSyncManager.autoBackupIfConfigured()
            } catch (e: Exception) {
                // ignore for auto-sync
            }
        }
    }

    // ---- Deleting an existing payment ----

    /** Delete an existing payment by its row id. */
    fun deletePayment(id: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deletePayment(id)
                triggerSync()
                onResult("Payment deleted")
            } catch (e: Exception) {
                onResult("Failed to delete: ${e.message}")
            }
        }
    }

    /** Pre-select a student by ID (used when navigating from seat popup â†’ Log Payment). */
    fun selectStudentById(studentId: Long) {
        viewModelScope.launch {
            val s = repository.getStudent(studentId)
            if (s != null) {
                selectStudent(s)
            }
        }
    }

    /** Persist the edited payment, keeping its original row id. */
    fun saveEdit() {
        val d = _uiState.value.edit ?: return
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
                paymentTimestamp = System.currentTimeMillis(),
                remarks = d.remarks.trim().ifBlank { null }
            )
            if (!repository.updatePayment(updated)) {
                _uiState.value = _uiState.value.copy(message = "Could not update payment")
                return@launch
            }
            _uiState.value = _uiState.value.copy(edit = null, message = "Payment updated")
        }
    }

    fun cancelEdit() {
        _uiState.value = _uiState.value.copy(edit = null)
    }
}

