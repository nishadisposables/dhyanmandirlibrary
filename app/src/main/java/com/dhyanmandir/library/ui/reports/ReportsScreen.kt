package com.dhyanmandir.library.ui.reports

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.ui.reports.ExpenseFilterProps
import com.dhyanmandir.library.ui.reports.IncomeFilterProps
import com.dhyanmandir.library.ui.reports.SeatFilterProps
import com.dhyanmandir.library.ui.theme.ProfitGreen
import com.dhyanmandir.library.ui.theme.LossRed
import com.dhyanmandir.library.util.Money
import com.dhyanmandir.library.util.PdfReportGenerator
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onSetTab: (ReportTab) -> Unit,
    onLedgerFromDate: (String?) -> Unit,
    onLedgerToDate: (String?) -> Unit,
    onLedgerSearch: (String) -> Unit,
    onLedgerMode: (PaymentMode?) -> Unit,
    onTypeFilter: (LedgerTypeFilter) -> Unit,
    onClearLedgerFilters: () -> Unit,
    onSeatByMonth: (Boolean) -> Unit,
    onSeatMonth: (String) -> Unit,
    onSeatYear: (String) -> Unit,
    onSeatSearch: (String) -> Unit,
    onSeatExportPdf: () -> Unit,
    onClearSeatFilters: () -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf(state.searchQuery) }

    // Holds the PDF that is waiting to be written once the user picks a save location.
    var pendingPdfFile by remember { mutableStateOf<File?>(null) }
    // System "Save as" picker (defaults to Downloads). No storage permission required.
    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val file = pendingPdfFile
        if (uri != null && file != null) {
            scope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { it.copyTo(out) }
                    }
                    pendingPdfFile = null
                    Toast.makeText(context, "Saved: " + file.name, Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Save failed: " + e.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        // Header: back arrow + title
        Row(modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Button(onClick = { /* back */ }, modifier = Modifier.size(44.dp)) {
                Text("←", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "Report of Dhyan Mandir Library",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
        }

        // Tab chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            FilterChip(
                selected = state.tab == ReportTab.Ledger,
                onClick = { onSetTab(ReportTab.Ledger) },
                label = { Text("Ledger") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = state.tab == ReportTab.Seat,
                onClick = { onSetTab(ReportTab.Seat) },
                label = { Text("Seat") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = state.tab == ReportTab.Expenses,
                onClick = { onSetTab(ReportTab.Expenses) },
                label = { Text("Expenses") },
                modifier = Modifier.weight(1f)
            )
        }

        // Filter controls based on current tab
        when (state.tab) {
            ReportTab.Ledger -> {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    // START DATE / END DATE buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                    ) {
                        DatePickerField(
                            isoDate = state.fromDate ?: "",
                            onDateSelected = { onLedgerFromDate(it) },
                            label = "Start Date",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        DatePickerField(
                            isoDate = state.toDate ?: "",
                            onDateSelected = { onLedgerToDate(it) },
                            label = "End Date",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Type filter
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.typeFilter == LedgerTypeFilter.All,
                            onClick = { onTypeFilter(LedgerTypeFilter.All) },
                            label = { Text("All") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.typeFilter == LedgerTypeFilter.Payment,
                            onClick = { onTypeFilter(LedgerTypeFilter.Payment) },
                            label = { Text("Payments") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.typeFilter == LedgerTypeFilter.Expense,
                            onClick = { onTypeFilter(LedgerTypeFilter.Expense) },
                            label = { Text("Expenses") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            ReportTab.Seat -> {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    SeatFilters(
                        state = state,
                        props = SeatFilterProps(
                            onByMonth = onSeatByMonth,
                            onMonth = onSeatMonth,
                            onYear = onSeatYear,
                            onSearch = onSeatSearch,
                            onExportPdf = onSeatExportPdf,
                            onClear = onClearSeatFilters
                        )
                    )
                }
            }
            ReportTab.Expenses -> {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    ExpenseFilters(
                        state = state,
                        from = state.fromDate ?: "",
                        to = state.toDate ?: "",
                        onFrom = onLedgerFromDate,
                        onTo = onLedgerToDate,
                        onClear = onClearLedgerFilters,
                        props = ExpenseFilterProps(
                            onTitle = { onTypeFilter(LedgerTypeFilter.Expense) },
                            onMode = { onLedgerMode(it) },
                            onAmount = { }
                        )
                    )
                }
            }
        }

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it; onLedgerSearch(it) },
            label = { Text("Search") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        // Net Balance summary card
        Card(elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Income Total", style = MaterialTheme.typography.bodyMedium)
                    Text(Money.format(state.incomeTotal), style = MaterialTheme.typography.bodyMedium, color = ProfitGreen)
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Expenses", style = MaterialTheme.typography.bodyMedium)
                    Text(Money.format(state.expenseTotal), style = MaterialTheme.typography.bodyMedium, color = LossRed)
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net Profit", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        Money.format(state.net),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.net >= 0) ProfitGreen else LossRed
                    )
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Entries", style = MaterialTheme.typography.bodySmall)
                    Text(
                        state.ledger.size.toString() + " entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Transaction list
        Text("Transactions", style = MaterialTheme.typography.titleMedium)
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            state.ledger.forEach { row ->
                Card(
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().padding(4.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(row.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Bal. " + Money.format(row.runningBalance),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (row.runningBalance >= 0) ProfitGreen else LossRed
                            )
                        }
                        Text(row.description, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (row.kind == LedgerKind.Income) "+" + Money.format(row.amount)
                                else "-" + Money.format(-row.amount),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (row.kind == LedgerKind.Income) ProfitGreen else LossRed,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Export buttons at bottom
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val file = PdfReportGenerator.generateLedger(context, state.ledger, state.incomeTotal, state.expenseTotal)
                            pendingPdfFile = file
                            createDocumentLauncher.launch("Ledger_Report_" + System.currentTimeMillis() + ".pdf")
                        } catch (e: Exception) {
                            Toast.makeText(context, "PDF failed: " + e.message, Toast.LENGTH_LONG).show()
                        }
                    }
                },




                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Download")
                Spacer(Modifier.size(4.dp))
                Text("Download")
            }
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val file = PdfReportGenerator.generateLedger(context, state.ledger, state.incomeTotal, state.expenseTotal)
                            PdfReportGenerator.share(context, file)
                        } catch (e: Exception) {
                            Toast.makeText(context, "PDF failed: " + e.message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share")
                Spacer(Modifier.size(4.dp))
                Text("Share")
            }
        }
    }
}

private fun fmt(v: Double): String = String.format("%.2f", v)
