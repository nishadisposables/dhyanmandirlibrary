package com.dhyanmandir.library.ui.expense

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.util.DateUtils

@Composable
fun ExpenseScreen(
    state: ExpenseUiState,
    onTitle: (String) -> Unit,
    onAmount: (String) -> Unit,
    onMode: (PaymentMode) -> Unit,
    onDate: (String) -> Unit,
    onRemarks: (String) -> Unit,
    onSave: () -> Unit,
    onClearMessage: () -> Unit,
    recentExpenses: List<Expense>,
    onEditExpense: (Expense) -> Unit,
    onEditTitle: (String) -> Unit,
    onEditAmount: (String) -> Unit,
    onEditMode: (PaymentMode) -> Unit,
    onEditDate: (String) -> Unit,
    onEditRemarks: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    snackbar: SnackbarHostState
) {
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); onClearMessage() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Expense Entry", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

        OutlinedTextField(state.title, onTitle, label = { Text("Title / Category (e.g. Electricity)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.amount, onAmount, label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Mode:", style = MaterialTheme.typography.bodyLarge)
            RadioButton(selected = state.mode == PaymentMode.Cash, onClick = { onMode(PaymentMode.Cash) })
            Text("Cash")
            RadioButton(selected = state.mode == PaymentMode.Online, onClick = { onMode(PaymentMode.Online) })
            Text("Online")
        }

        DatePickerField(state.date, onDate, label = "Date")
        OutlinedTextField(state.remarks, onRemarks, label = { Text("Remarks (optional)") }, modifier = Modifier.fillMaxWidth())

        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save Expense") }

        if (recentExpenses.isNotEmpty()) {
            Text(
                "Recent expenses (tap Edit to correct an entry)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            recentExpenses.forEach { e ->
                Card(elevation = CardDefaults.cardElevation(1.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Rs. ${e.amount} - ${DateUtils.display(e.expenseDate)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                e.paymentMode.name + (e.remarks?.let { " - $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onEditExpense(e) }) { Text("Edit") }
                    }
                }
            }
        }
    }

    state.edit?.let { draft ->
        ExpenseEditDialog(
            draft = draft,
            onTitle = onEditTitle,
            onAmount = onEditAmount,
            onMode = onEditMode,
            onDate = onEditDate,
            onRemarks = onEditRemarks,
            onSave = onSaveEdit,
            onDismiss = onCancelEdit
        )
    }
}
