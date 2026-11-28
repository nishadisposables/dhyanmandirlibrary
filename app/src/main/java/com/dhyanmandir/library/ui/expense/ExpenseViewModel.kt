package com.dhyanmandir.library.ui.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * An expense being modified. [original] keeps the untouched row so the update writes
 * back to the same row id (and therefore the same synced Google Sheets row).
 */
data class ExpenseEditDraft(
    val original: Expense,
    val title: String,
    val amount: String,
    val mode: PaymentMode,
    val date: String,
    val remarks: String
)

data class ExpenseUiState(
    val title: String = "",
    val amount: String = "",
    val mode: PaymentMode = PaymentMode.Cash,
    val date: String = DateUtils.todayIso(),
    val remarks: String = "",
    val message: String? = null,
    val saved: Boolean = false,
    val edit: ExpenseEditDraft? = null
)

class ExpenseViewModel(
    private val repository: LibraryRepository,
    private val driveManager: LocalBackupManager,
    private val sheetsSyncManager: SheetsSyncManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpenseUiState())
    val uiState: StateFlow<ExpenseUiState> = _uiState

    /** Recent expenses (newest first) so a wrongly entered row can be edited later. */
    val recentExpenses: StateFlow<List<Expense>> =
        repository.observeExpenses()
            .map { it.take(50) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onTitle(v: String) { _uiState.value = _uiState.value.copy(title = v) }
    fun onAmount(v: String) { _uiState.value = _uiState.value.copy(amount = v.filter { it.isDigit() || it == '.' }) }
    fun onMode(m: PaymentMode) { _uiState.value = _uiState.value.copy(mode = m) }
    fun onDate(v: String) { _uiState.value = _uiState.value.copy(date = v) }
    fun onRemarks(v: String) { _uiState.value = _uiState.value.copy(remarks = v) }
    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null, saved = false) }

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

    fun save() {
        viewModelScope.launch {
            val s = _uiState.value
            val amountValue = s.amount.toDoubleOrNull()
            if (s.title.isBlank()) {
                _uiState.value = s.copy(message = "Enter an expense title")
                return@launch
            }
            if (amountValue == null || amountValue <= 0) {
                _uiState.value = s.copy(message = "Enter a valid amount")
                return@launch
            }
            repository.insertExpense(
                Expense(
                    title = s.title.trim(),
                    amount = amountValue,
                    paymentMode = s.mode,
                    expenseDate = s.date,
                    remarks = s.remarks.trim().ifBlank { null }
                )
            )
            _uiState.value = ExpenseUiState(message = "Expense saved", saved = true)
            triggerSync()
        }
    }

    // ---- Editing an existing expense ----

    /** Open the edit sheet for [expense]; the draft is pre-filled from the stored row. */
    fun openEdit(expense: Expense) {
        _uiState.value = _uiState.value.copy(
            edit = ExpenseEditDraft(
                original = expense,
                title = expense.title,
                amount = expense.amount.toString(),
                mode = expense.paymentMode,
                date = expense.expenseDate,
                remarks = expense.remarks.orEmpty()
            )
        )
    }

    fun onEditTitle(v: String) = editDraft { it.copy(title = v) }
    fun onEditAmount(v: String) = editDraft { it.copy(amount = v.filter { c -> c.isDigit() || c == '.' }) }
    fun onEditMode(m: PaymentMode) = editDraft { it.copy(mode = m) }
    fun onEditDate(v: String) = editDraft { it.copy(date = v) }
    fun onEditRemarks(v: String) = editDraft { it.copy(remarks = v) }

    /** Apply [transform] to the open edit draft (no-op when no draft is open). */
    private fun editDraft(transform: (ExpenseEditDraft) -> ExpenseEditDraft) {
        val current = _uiState.value.edit ?: return
        _uiState.value = _uiState.value.copy(edit = transform(current))
    }

    fun cancelEdit() { _uiState.value = _uiState.value.copy(edit = null) }

    /** Persist the edited expense, keeping its original row id. */
    fun saveEdit() {
        val d = _uiState.value.edit ?: return
        val amountValue = d.amount.toDoubleOrNull()
        if (d.title.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "Enter an expense title")
            return
        }
        if (amountValue == null || amountValue <= 0) {
            _uiState.value = _uiState.value.copy(message = "Enter a valid amount")
            return
        }
        viewModelScope.launch {
            val updated = d.original.copy(
                title = d.title.trim(),
                amount = amountValue,
                paymentMode = d.mode,
                expenseDate = d.date,
                remarks = d.remarks.trim().ifBlank { null }
            )
            if (!repository.updateExpense(updated)) {
                _uiState.value = _uiState.value.copy(message = "Could not update expense")
                return@launch
            }
            _uiState.value = _uiState.value.copy(edit = null, message = "Expense updated")
            triggerSync()
        }
    }
}
