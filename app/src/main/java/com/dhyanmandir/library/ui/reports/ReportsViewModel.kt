package com.dhyanmandir.library.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.data.local.dao.PaymentWithStudent
import com.dhyanmandir.library.data.local.dao.SeatRevenueRow
import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch

enum class ReportTab { Ledger, Seat, Expenses 
}
enum class LedgerKind { Income, Expense 
}
/** Filter scope for ledger entries shown in the report list. */
enum class LedgerTypeFilter { All, Payment, Expense 
}
/** Encapsulates ledger filters so they can be observed as a single flow. */
private data class LedgerFilter(
    val fromDate: String?,           // ISO date; empty = no constraint
    val toDate: String?,            // ISO date; empty = no constraint
    val searchQuery: String,
    val mode: PaymentMode?,
    val typeFilter: LedgerTypeFilter,
    /**
     * When true (default: set by `setTab(ReportTab.Ledger)`), income payments are
     * filtered by their actual [Payment.paymentTimestamp] instead of the
     * period coverage window (`fromDate`..`toDate`). This matters for profit/loss
     * reports: a payment logged on Jan 5 shouldn't count towards revenue until
     * Jan 10 even if its `fromDate`/`toDate` fall within a later coverage window.
     */
    val paymentsByTimestamp: Boolean = false
)

data class LedgerRow(
    val date: String,
    val description: String,
    val amount: Double,
    val kind: LedgerKind,
    val studentId: Long? = null,
    val expenseId: Long? = null,
    var runningBalance: Double = 0.0
)

data class ReportsUiState(
    val tab: ReportTab = ReportTab.Ledger,
    val fromDate: String? = null,
    val toDate: String? = null,
    val searchQuery: String = "",
    val mode: PaymentMode? = null,
    val typeFilter: LedgerTypeFilter = LedgerTypeFilter.All,
    val incomeStudent: String = "",
    val incomeMode: PaymentMode? = null,
    val incomeAmount: String = "",
    val expenseTitle: String = "",
    val expenseMode: PaymentMode? = null,
    val expenseAmount: String = "",
    val ledger: List<LedgerRow> = emptyList(),
    val incomeTotal: Double = 0.0,
    val expenseTotal: Double = 0.0,
    val seatMonth: String = DateUtils.currentMonthKey(),
    val seatYear: String = DateUtils.currentYearKey(),
    val seatByMonth: Boolean = true,
    val seatSearch: String = "",
    val seatResults: List<SeatRevenueRow> = emptyList()
) {
    val net: Double get() = incomeTotal - expenseTotal
    val seatTotal: Double get() = seatResults.sumOf { it.total }
    val seatCash: Double get() = seatResults.sumOf { it.cashTotal }
    val seatOnline: Double get() = seatResults.sumOf { it.onlineTotal }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(private val repository: LibraryRepository) : ViewModel() {

    private val _state = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _state

    private val allPaymentsWithStudent = repository.observePaymentsWithStudent()
    private val allExpenses = repository.observeExpenses()

    private val ledgerFilter = MutableStateFlow(
        LedgerFilter(
            fromDate = null,  // now means "filter by paymentTimestamp >= this"
            toDate = null,    // now means "filter by paymentTimestamp <= this"
            searchQuery = "",
            mode = null,
            typeFilter = LedgerTypeFilter.All,
            paymentsByTimestamp = true // default tab is Ledger -> filter by actual payment date
        )
    )

    private val seatPeriod = MutableStateFlow(
        Triple(DateUtils.currentMonthKey(), DateUtils.currentYearKey(), true)
    )
    private val seatSearchTrigger = MutableStateFlow("")

    init {
        viewModelScope.launch {
            combine(
                allPaymentsWithStudent,
                allExpenses,
                ledgerFilter,
                seatPeriod.combine(seatSearchTrigger) { (month, year, byMonth), search ->
                    Triple(
                        first = if (byMonth) month else null,
                        second = if (!byMonth) year else null,
                        third = search
                    )
                }
                .flatMapLatest { (month, year, search) ->
                    repository.observeSeatRevenue(month = month, year = year, search = search)
                }
            ) { payments, expenses, filter, seats ->
                val state = _state.value
                val filterStart = filter.fromDate ?: ""
                val filterEnd = filter.toDate ?: ""
                val modeFilter = filter.mode
                val query = filter.searchQuery.trim().lowercase()

                val filteredPayments = payments.filter { p ->  // PaymentWithStudent type inferred
                    // Filter by payment date (when money actually arrived) when enabled,
                    // otherwise fall back to the coverage period (fromDate..toDate).
                    val dateMatch = if (filter.paymentsByTimestamp) {
                        val paymentDate = DateUtils.millisToIso(p.payment.paymentTimestamp)
                        (filterStart.isEmpty() || paymentDate >= filterStart) &&
                        (filterEnd.isEmpty() || paymentDate <= filterEnd)
                    } else {
                        (filterStart.isEmpty() || p.payment.toDate >= filterStart) &&
                        (filterEnd.isEmpty() || p.payment.fromDate <= filterEnd)
                    }
                    dateMatch &&
                    (query.isEmpty() || p.studentName.lowercase().contains(query)) &&
                    (modeFilter == null || p.payment.paymentMode == modeFilter)
                
                }
                val filteredExpenses = expenses.filter { e ->  // Expense type inferred
                    (filterStart.isEmpty() || e.expenseDate >= filterStart) &&
                    (filterEnd.isEmpty() || e.expenseDate <= filterEnd) &&
                    (query.isEmpty() || e.title.lowercase().contains(query)) &&
                    (modeFilter == null || e.paymentMode == modeFilter)
                }
                
                // Apply type filter: show only payments, only expenses, or both
                val typeFilter = filter.typeFilter
                val showPayments = typeFilter != LedgerTypeFilter.Expense
                val showExpenses = typeFilter != LedgerTypeFilter.Payment

                val ledger = mutableListOf<LedgerRow>()
                if (showPayments) {
                    for (p in filteredPayments) {
                        val paymentDisplayDate = if (filter.paymentsByTimestamp) {
                            DateUtils.millisToIso(p.payment.paymentTimestamp)
                        } else {
                            p.payment.toDate
                        }
                        ledger.add(LedgerRow(
                            date = DateUtils.display(paymentDisplayDate) ?: paymentDisplayDate,
                            description = formatPaymentDesc(p),
                            amount = p.payment.amount,
                            kind = LedgerKind.Income,
                            studentId = p.payment.studentId
                        ))
                    }
                }
                if (showExpenses) {
                    for (e in filteredExpenses) {
                        ledger.add(LedgerRow(
                            date = DateUtils.display(e.expenseDate) ?: e.expenseDate,
                            description = e.title,
                            amount = -e.amount,
                            kind = LedgerKind.Expense,
                            expenseId = e.id
                        ))
                    }
                }
                ledger.sortWith(compareBy<LedgerRow> { -computeSortKey(it.date) })

                // Compute running balance from oldest → newest, then keep display order newest-first
                val sortedAsc = ledger.sortedBy<LedgerRow, Long> { row: LedgerRow -> computeSortKey(row.date) }
                var running = 0.0
                val withBalances = sortedAsc.onEach {
                    running += it.amount
                    it.runningBalance = running
                }.reversed()

                val incomeTotal = if (showPayments) filteredPayments.sumOf { it.payment.amount } else 0.0
                val expenseTotal = if (showExpenses) filteredExpenses.sumOf { it.amount } else 0.0

                _state.value = state.copy(
                    ledger = withBalances,
                    incomeTotal = incomeTotal,
                    expenseTotal = expenseTotal,
                    seatResults = seats
                )
            }.collect { }
        }
    }
    fun computeSortKey(date: String): Long {
        val parsed = DateUtils.parse(date) ?: return 0L
        return parsed.toEpochDay()
    }
    suspend fun formatPaymentDesc(p: PaymentWithStudent): String {
        val from = DateUtils.display(p.payment.fromDate)
        val to = DateUtils.display(p.payment.toDate)
        val seat = repository.getStudent(p.payment.studentId)?.seatNumber
        val paidOn = DateUtils.displayTimestamp(p.payment.paymentTimestamp)
        val parts = listOfNotNull(
            p.studentName,
            seat?.let { "Seat $it" },
            p.payment.remarks,
            "$from to $to",
            "Paid on $paidOn"
        )
        return parts.joinToString(" ")
    }
    fun setTab(t: ReportTab) {
        val s = _state.value
        _state.value = s.copy(tab = t)
        syncPaymentsByTimestamp()
    }
    private fun syncPaymentsByTimestamp() {
        ledgerFilter.value = ledgerFilter.value.copy(
            paymentsByTimestamp = _state.value.tab == ReportTab.Ledger
        )
    }
    fun setLedgerFromDate(v: String?) {
        val s = _state.value
        _state.value = s.copy(fromDate = v)
        ledgerFilter.value = LedgerFilter(v, s.toDate, s.searchQuery, s.mode, s.typeFilter, s.tab == ReportTab.Ledger)
    }
    fun setLedgerToDate(v: String?) {
        val s = _state.value
        _state.value = s.copy(toDate = v)
        ledgerFilter.value = LedgerFilter(s.fromDate, v, s.searchQuery, s.mode, s.typeFilter, s.tab == ReportTab.Ledger)
    }
    fun setLedgerSearch(q: String) {
        val s = _state.value
        _state.value = s.copy(searchQuery = q)
        ledgerFilter.value = LedgerFilter(s.fromDate, s.toDate, q, s.mode, s.typeFilter, s.tab == ReportTab.Ledger)
    }
    fun setLedgerMode(m: PaymentMode?) {
        val s = _state.value
        _state.value = s.copy(mode = m)
        ledgerFilter.value = LedgerFilter(s.fromDate, s.toDate, s.searchQuery, m, s.typeFilter, s.tab == ReportTab.Ledger)
    }
    fun setTypeFilter(t: LedgerTypeFilter) {
        val s = _state.value
        _state.value = s.copy(typeFilter = t)
        ledgerFilter.value = LedgerFilter(s.fromDate, s.toDate, s.searchQuery, s.mode, t, s.tab == ReportTab.Ledger)
    }
    fun clearLedgerFilters() {
        val s = _state.value
        _state.value = s.copy(fromDate = null, toDate = null, searchQuery = "", mode = null)
        ledgerFilter.value = LedgerFilter(null, null, "", null, s.typeFilter, s.tab == ReportTab.Ledger)
    }
    
    fun setSeatByMonth(byMonth: Boolean) {
        _state.value = _state.value.copy(seatByMonth = byMonth)
        seatPeriod.value = seatPeriod.value.copy(second = seatPeriod.value.second, third = byMonth)
    }
    fun setSeatMonth(month: String) {
        _state.value = _state.value.copy(seatMonth = month)
        seatPeriod.value = seatPeriod.value.copy(first = month)
    }
    fun setSeatYear(year: String) {
        _state.value = _state.value.copy(seatYear = year)
        seatPeriod.value = seatPeriod.value.copy(second = year)
    }
    fun clearSeatFilters() {
        _state.value = _state.value.copy(seatMonth = DateUtils.currentMonthKey(), seatYear = DateUtils.currentYearKey(), seatByMonth = true)
        seatPeriod.value = seatPeriod.value.copy(first = DateUtils.currentMonthKey(), second = DateUtils.currentYearKey())
    }
    fun setSeatSearch(q: String) {
        update { it.copy(seatSearch = q) }
        seatSearchTrigger.value = q
    }

    /** Placeholder for PDF export: the UI layer owns the Context needed to write the file. */
    fun exportSeatReportPdf() {
        // Handled at the UI layer; kept here so the ReportsScreen callback resolves.
    }
    
    fun setIncomeStudent(v: String) { update { it.copy(incomeStudent = v) } }
    fun setIncomeMode(m: PaymentMode?) { update { it.copy(incomeMode = m) } }
    fun setIncomeAmount(v: String) { update { it.copy(incomeAmount = v) } }
    fun clearIncomeFilters() { update { it.copy(incomeStudent = "", incomeMode = null, incomeAmount = "", fromDate = null, toDate = null, searchQuery = "", mode = null) } }
    fun setExpenseTitle(v: String) { update { it.copy(expenseTitle = v) } }
    fun setExpenseMode(m: PaymentMode?) { update { it.copy(expenseMode = m) } }
    fun setExpenseAmount(v: String) { update { it.copy(expenseAmount = v) } }
    fun clearExpenseFilters() { update { it.copy(expenseTitle = "", expenseMode = null, expenseAmount = "", fromDate = null, toDate = null, searchQuery = "", mode = null) } }
    private fun update(transform: (ReportsUiState) -> ReportsUiState) {
        _state.value = transform(_state.value)
    }
}
