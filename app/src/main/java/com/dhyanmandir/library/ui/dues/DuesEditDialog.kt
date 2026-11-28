package com.dhyanmandir.library.ui.dues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.ui.components.TimePickerField

/**
 * Full editor for a student's dues entry. It edits the payment that currently
 * carries the "paid up to" date, keeping the original row id on save.
 */
@Composable
fun DuesEditDialog(
    state: DuesEditDialogState,
    onAmount: (String) -> Unit,
    onMode: (PaymentMode) -> Unit,
    onFromDate: (String) -> Unit,
    onToDate: (String) -> Unit,
    onFromTime: (String) -> Unit,
    onToTime: (String) -> Unit,
    onRemarks: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Dues - " + state.studentName) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Editing the latest dues entry for this student.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.amount,
                    onValueChange = onAmount,
                    label = { Text("Amount (Rs.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mode:", style = MaterialTheme.typography.bodyLarge)
                    RadioButton(
                        selected = state.mode == PaymentMode.Cash,
                        onClick = { onMode(PaymentMode.Cash) }
                    )
                    Text("Cash")
                    RadioButton(
                        selected = state.mode == PaymentMode.Online,
                        onClick = { onMode(PaymentMode.Online) }
                    )
                    Text("Online")
                }
                DatePickerField(state.fromDate, onFromDate, label = "From date")
                DatePickerField(state.toDate, onToDate, label = "Paid up to")
                TimePickerField(state.fromTime, onFromTime, label = "From time (optional)")
                TimePickerField(state.toTime, onToTime, label = "To time (optional)")
                OutlinedTextField(
                    value = state.remarks,
                    onValueChange = onRemarks,
                    label = { Text("Remarks (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
