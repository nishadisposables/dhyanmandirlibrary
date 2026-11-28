package com.dhyanmandir.library.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.util.DateUtils

/** Callbacks for the income filter panel. */
data class IncomeFilterProps(
    val onStudent: (String) -> Unit,
    val onMode: (PaymentMode?) -> Unit,
    val onAmount: (String) -> Unit
)

/** Callbacks for the expense filter panel. */
data class ExpenseFilterProps(
    val onTitle: (String) -> Unit,
    val onMode: (PaymentMode?) -> Unit,
    val onAmount: (String) -> Unit
)

/** Callbacks for the seat-wise revenue panel. */
data class SeatFilterProps(
    val onByMonth: (Boolean) -> Unit,
    val onMonth: (String) -> Unit,
    val onYear: (String) -> Unit,
    val onSearch: (String) -> Unit,
    val onExportPdf: () -> Unit,
    val onClear: () -> Unit
)

@Composable
fun IncomeFilters(
    state: ReportsUiState,
    from: String,
    to: String,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    props: IncomeFilterProps,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(state.incomeStudent, props.onStudent, label = { Text("Student name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ModeRow(state.incomeMode, props.onMode)
        OutlinedTextField(state.incomeAmount, props.onAmount, label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DatePickerField(from.ifBlank { DateUtils.todayIso() }, onFrom, label = "From", modifier = Modifier.weight(1f))
            DatePickerField(to.ifBlank { DateUtils.todayIso() }, onTo, label = "To", modifier = Modifier.weight(1f))
        }
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text("Clear filters") }
    }
}

@Composable
fun ExpenseFilters(
    state: ReportsUiState,
    from: String,
    to: String,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    props: ExpenseFilterProps,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(state.expenseTitle, props.onTitle, label = { Text("Title (e.g. Electricity)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ModeRow(state.expenseMode, props.onMode)
        OutlinedTextField(state.expenseAmount, props.onAmount, label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DatePickerField(from.ifBlank { DateUtils.todayIso() }, onFrom, label = "From", modifier = Modifier.weight(1f))
            DatePickerField(to.ifBlank { DateUtils.todayIso() }, onTo, label = "To", modifier = Modifier.weight(1f))
        }
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text("Clear filters") }
    }
}

@Composable
private fun ModeRow(selected: PaymentMode?, onSelect: (PaymentMode?) -> Unit) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Mode:", style = MaterialTheme.typography.bodyLarge)
        ModePill("Any", selected == null) { onSelect(null) }
        ModePill("Cash", selected == PaymentMode.Cash) { onSelect(PaymentMode.Cash) }
        ModePill("Online", selected == PaymentMode.Online) { onSelect(PaymentMode.Online) }
    }
}

@Composable
private fun ModePill(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Text(label, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

/** Period + search controls for the seat-wise revenue report. */
@Composable
fun SeatFilters(state: ReportsUiState, props: SeatFilterProps) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            ModePill("Monthly", state.seatByMonth) { props.onByMonth(true) }
            ModePill("Yearly", !state.seatByMonth) { props.onByMonth(false) }
        }
        if (state.seatByMonth) {
            OutlinedTextField(
                state.seatMonth, { props.onMonth(it) },
                label = { Text("Month (yyyy-MM)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                state.seatYear, { props.onYear(it) },
                label = { Text("Year (yyyy)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            state.seatSearch, { props.onSearch(it) },
            label = { Text("Search seat or student") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = props.onExportPdf, modifier = Modifier.fillMaxWidth()) {
            Text("Export Seat Report to PDF")
        }
        OutlinedButton(onClick = props.onClear, modifier = Modifier.fillMaxWidth()) {
            Text("Clear Filters")
        }
    }
}
