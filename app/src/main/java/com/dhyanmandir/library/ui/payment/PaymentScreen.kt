package com.dhyanmandir.library.ui.payment

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.TextButton
import com.dhyanmandir.library.data.local.dao.PaymentWithStudent
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.ui.components.ModeChip
import com.dhyanmandir.library.util.DateUtils

@Composable
fun PaymentScreen(
    state: PaymentUiState,
    onSearch: (String) -> Unit,
    onSelectStudent: (com.dhyanmandir.library.data.local.entity.Student) -> Unit,
    onEnableNew: (String) -> Unit,
    onAmount: (String) -> Unit,
    onMode: (PaymentMode) -> Unit,
    onFromDate: (String) -> Unit,
    onToDate: (String) -> Unit,
    onRemarks: (String) -> Unit,
    onNewName: (String) -> Unit,
    onNewPhone: (String) -> Unit,
    onNewSeat: (String) -> Unit,
    onSave: () -> Unit,
    onClearMessage: () -> Unit,
    recentPayments: List<PaymentWithStudent>,
    onEditPayment: (Payment, String) -> Unit,
    onEditAmount: (String) -> Unit,
    onEditMode: (PaymentMode) -> Unit,
    onEditFromDate: (String) -> Unit,
    onEditToDate: (String) -> Unit,
    onEditRemarks: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onDeletePayment: (Long, (String) -> Unit) -> Unit,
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
        Text("Payment Entry", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearch,
            label = { Text("Student name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Suggestions (existing students) OR new-student entry.
        if (state.suggestions.isNotEmpty() && state.selectedStudent == null) {
            Card(elevation = CardDefaults.cardElevation(2.dp)) {
                Column {
                    state.suggestions.forEach { s ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStudent(s) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(s.name, style = MaterialTheme.typography.bodyLarge)
                                val detail = listOfNotNull(s.phone, s.seatNumber?.let { "Seat $it" })
                                    .joinToString("  •  ")
                                if (detail.isNotBlank()) {
                                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.selectedStudent != null) {
            SelectedStudentCard(state)
        } else if (state.isNewStudent) {
            NewStudentCard(state, onNewName, onNewPhone, onNewSeat)
        } else if (state.searchQuery.isNotBlank() && state.suggestions.none { it.name.equals(state.searchQuery, true) }) {
            Button(onClick = { onEnableNew(state.searchQuery) }, modifier = Modifier.fillMaxWidth()) {
                Text("Add \"${state.searchQuery}\" as new student")
            }
        }

        if (state.selectedStudent != null || state.isNewStudent) {
            PaymentFields(state, onAmount, onMode, onFromDate, onToDate, onRemarks)
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save Payment") }
        }

        if (recentPayments.isNotEmpty()) {
            Text(
                "Recent payments (tap Edit to correct an entry)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            recentPayments.forEach { row ->
                Card(elevation = CardDefaults.cardElevation(1.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(row.studentName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Rs. ${row.payment.amount} - ${DateUtils.display(row.payment.fromDate)} to ${DateUtils.display(row.payment.toDate)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                row.payment.paymentMode.name + (row.payment.remarks?.let { " - $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onEditPayment(row.payment, row.studentName) }) {
                            Text("Edit")
                        }
                        TextButton(onClick = { onDeletePayment(row.payment.id, { }) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    state.edit?.let { draft ->
        PaymentEditDialog(
            draft = draft,
            onAmount = onEditAmount,
            onMode = onEditMode,
            onFromDate = onEditFromDate,
            onToDate = onEditToDate,
            onRemarks = onEditRemarks,
            onSave = onSaveEdit,
            onDismiss = onCancelEdit
        )
    }
}
@Composable
private fun SelectedStudentCard(state: PaymentUiState) {
    val s = state.selectedStudent ?: return
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(s.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            s.phone?.let { Text("Phone: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer) }
            s.seatNumber?.let { Text("Seat: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer) }
            if (state.selectedHistory.isNotEmpty()) {
                Text("Last paid to: ${DateUtils.display(state.selectedHistory.first().toDate)}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun NewStudentCard(
    state: PaymentUiState,
    onName: (String) -> Unit,
    onPhone: (String) -> Unit,
    onSeat: (String) -> Unit
) {
    Card(elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("New student", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(state.newStudentName, onName, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state.newStudentPhone, onPhone, label = { Text("Phone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state.newStudentSeat, onSeat, label = { Text("Seat number (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PaymentFields(
    state: PaymentUiState,
    onAmount: (String) -> Unit,
    onMode: (PaymentMode) -> Unit,
    onFromDate: (String) -> Unit,
    onToDate: (String) -> Unit,
    onRemarks: (String) -> Unit
) {
    OutlinedTextField(state.amount, onAmount, label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Mode:", style = MaterialTheme.typography.bodyLarge)
        RadioButton(selected = state.mode == PaymentMode.Cash, onClick = { onMode(PaymentMode.Cash) })
        Text("Cash")
        RadioButton(selected = state.mode == PaymentMode.Online, onClick = { onMode(PaymentMode.Online) })
        Text("Online")
    }
    DatePickerField(state.fromDate, onFromDate, label = "From date")
    DatePickerField(state.toDate, onToDate, label = "To date")
    OutlinedTextField(state.remarks, onRemarks, label = { Text("Remarks (optional)") }, modifier = Modifier.fillMaxWidth())
}
