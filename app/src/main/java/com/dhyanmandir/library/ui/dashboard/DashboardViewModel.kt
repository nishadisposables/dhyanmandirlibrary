package com.dhyanmandir.library.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.data.local.dao.SeatRevenueRow
import com.dhyanmandir.library.data.local.dao.StudentWithPaidTo
import com.dhyanmandir.library.ui.students.StudentEditResult
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.local.entity.SeatRow
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** How the Dashboard profit/loss window is chosen. */
enum class PeriodMode { Month, Year }


/** Encapsulates period filters so they can be observed as a single flow. */
private data class PeriodFilter(
    val periodMode: PeriodMode,
    val month: String,
    val year: String
)

data class DashboardUiState(
    val periodMode: PeriodMode = PeriodMode.Month,
    val month: String = DateUtils.currentMonthKey(),
    val year: String = DateUtils.currentYearKey(),
    val net: Double = 0.0,
    val income: Double = 0.0,
    val expense: Double = 0.0,
    val studentCount: Int = 0,
    val dueCount: Int = 0,
    val profile: LibraryProfile = LibraryProfile(),
    val seatRows: List<SeatRow> = emptyList(),
    val seatOccupants: List<StudentWithPaidTo> = emptyList(),
    val seatRevenue: List<SeatRevenueRow> = emptyList(),
    val message: String? = null,
    val isSyncing: Boolean = false,
    val isDarkTheme: Boolean = false
) {

    /** Start ISO date derived from [periodMode], [month], [year]. */
    val fromDate: String
        get() = when (periodMode) {
            PeriodMode.Month -> {
                val parts = month.split("-")
                if (parts.size == 2) {
                    val y = parts[0].toIntOrNull() ?: 0
                    val m = parts[1].toIntOrNull() ?: 1
                    DateUtils.toIso(y, m, 1)
                } else {
                    DateUtils.todayIso()
                }
            }
            PeriodMode.Year -> DateUtils.toIso(year.toIntOrNull() ?: 0, 1, 1)
        }

    /** End ISO date derived from [periodMode], [month], [year]. */
    val toDate: String
        get() = when (periodMode) {
            PeriodMode.Month -> {
                val parts = month.split("-")
                if (parts.size == 2) {
                    val y = parts[0].toIntOrNull() ?: 0
                    val m = parts[1].toIntOrNull() ?: 1
                    val cal = java.util.Calendar.getInstance()
                    cal.set(y, m - 1, 1)
                    val lastDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                    DateUtils.toIso(y, m, lastDay)
                } else {
                    DateUtils.todayIso()
                }
            }
            PeriodMode.Year -> DateUtils.toIso(year.toIntOrNull() ?: 0, 12, 31)
        }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: LibraryRepository,
    private val localBackupManager: LocalBackupManager,
    private val sheetsSyncManager: SheetsSyncManager
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _state

    private val periodFilter = MutableStateFlow(
        PeriodFilter(
            periodMode = PeriodMode.Month,
            month = DateUtils.currentMonthKey(),
            year = DateUtils.currentYearKey()
        )
    )

    private val profileFlow = repository.observeProfile()
        .map { p: LibraryProfile? -> p ?: LibraryProfile() }

    private val seatRevenueFlow = periodFilter.flatMapLatest { pf ->
        repository.observeSeatRevenue(month = pf.month, year = pf.year)
    }
    private val seatRowsFlow = repository.observeSeatRows()
    private val seatOccupantsFlow = repository.observeStudentsWithPaidTo()
    // Income: sum of payments whose paymentTimestamp falls in the selected period
    private val incomeFlow = combine(periodFilter, repository.observePaymentsWithStudent()) { pf, payments ->
        payments.filter { p ->
            val paymentDate = DateUtils.millisToIso(p.payment.paymentTimestamp)
            when (pf.periodMode) {
                PeriodMode.Month -> paymentDate.take(7) == pf.month
                PeriodMode.Year -> paymentDate.take(4) == pf.year
            }
        }.sumOf { it.payment.amount }
    }
    // Expense: sum of expenses whose expense_date falls in the selected period
    private val expenseFlow = combine(periodFilter, repository.observeExpenses()) { pf, expenses ->
        expenses.filter { e ->
            when (pf.periodMode) {
                PeriodMode.Month -> e.expenseDate.take(7) == pf.month
                PeriodMode.Year -> e.expenseDate.take(4) == pf.year
            }
        }.sumOf { it.amount }
    }
    private val studentCountFlow = repository.observeStudentCount()
    private val dueCountFlow = repository.observeDueCount(DateUtils.todayIso())
    // Combine flows in groups of <= 5 to respect combine operator limit
    private val baseFlow = combine(
        periodFilter,
        profileFlow,
        seatRowsFlow,
        seatOccupantsFlow,
        seatRevenueFlow
    ) { filter, profile, seatRows, occupants, revenue -> DashboardUiState(
        periodMode = filter.periodMode,
        month = filter.month,
        year = filter.year,
        profile = profile,
        seatRows = seatRows,
        seatOccupants = occupants,
        seatRevenue = revenue
    )
    }

    private val dashboardFlow = combine(
        baseFlow,
        incomeFlow,
        expenseFlow,
        studentCountFlow,
        dueCountFlow
    ) { base, income, expense, studentCount, dueCount -> DashboardUiState(
        periodMode = base.periodMode,
        month = base.month,
        year = base.year,
        net = (income ?: 0.0) - (expense ?: 0.0),
        income = income ?: 0.0,
        expense = expense ?: 0.0,
        studentCount = studentCount,
        dueCount = dueCount,
        profile = base.profile,
        seatRows = base.seatRows,
        seatOccupants = base.seatOccupants,
        seatRevenue = base.seatRevenue
    )
    }

    init {
        viewModelScope.launch {
            dashboardFlow.collect { _state.value = it }
        }
    }

    fun setPeriodMode(mode: PeriodMode) {
        val current = periodFilter.value
        periodFilter.value = current.copy(periodMode = mode)
    }

    fun setMonth(month: String) {
        val current = periodFilter.value
        periodFilter.value = current.copy(month = month)
    }

    fun setYear(year: String) {
        val current = periodFilter.value
        periodFilter.value = current.copy(year = year)
    }

    fun shiftSeat(
        studentId: Long,
        name: String,
        seatNumber: Int,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            val isSeatOccupied = repository.isSeatTaken(seatNumber)
            if (isSeatOccupied) {
                onResult("Seat $seatNumber already allocated to another student")
                return@launch
            }
            try {
                repository.shiftSeat(studentId = studentId, seatNumber = seatNumber)
                triggerSync()
                onResult("Student shifted to seat $seatNumber")
            } catch (e: Exception) {
                onResult("Failed to shift seat: ${e.message}")
            }
        }
    }

    fun updateStudent(result: StudentEditResult, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.updateStudent(student = result.student)
                if (result.fromDate != null || result.toDate != null || result.fromTime != null || result.toTime != null) {
                    val studentId = result.student.id
                    val latest = repository.latestPaymentForStudent(studentId)
                    latest?.let { payment ->
                        val updated = payment.copy(
                            fromDate = result.fromDate ?: "",
                            toDate = result.toDate ?: "",
                            fromTime = result.fromTime ?: "",
                            toTime = result.toTime ?: ""
                        )
                        if (repository.updatePayment(updated)) {
                            onResult("Student and payment updated successfully")
                        } else {
                            onResult("Student updated but could not update payment")
                        }
                    } ?: onResult("No payment found for student")
                } else {
                    onResult("Student updated successfully")
                }
                triggerSync()
            } catch (e: Exception) {
                onResult("Failed to update student: ${e.message}")
            }
        }
    }

    private fun triggerSync() {
        viewModelScope.launch {
            try {
                localBackupManager.backupNow { success, message ->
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

    fun syncNow(onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSyncing = true)
            try {
                localBackupManager.backupNow { success, message ->
                    _state.value = _state.value.copy(isSyncing = false)
                    if (success) {
                        // Also attempt Sheets sync
                        sheetsSyncManager.autoBackupIfConfigured()
                        _state.value = _state.value.copy(message = "Backup complete")
                        onResult(true, null)
                    } else {
                        _state.value = _state.value.copy(message = message ?: "Backup failed")
                        onResult(false, message)
                    }
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(isSyncing = false)
                onResult(false, e.message ?: "Backup failed")
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        _state.value = _state.value.copy(isDarkTheme = enabled)
    }

    fun postpone(studentId: Long, newDate: String, remarks: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.postponeDues(studentId = studentId, originalDueDate = DateUtils.todayIso(), newDate = newDate, remarks = remarks)
                onResult("Postponed")
            } catch (e: Exception) {
                onResult("Failed: ${e.message}")
            }
        }
    }
}
