package com.dhyanmandir.library.ui.payment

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

/**
 * Edit an existing payment. The original row id is kept so saving overwrites the
 * stored payment (and its synced Sheets row) instead of creating a duplicate.
 */
@Composable
fun PaymentEditDialog(
    draft: PaymentEditDraft,
    onAmount: (String) -> Unit,
    onMode: (PaymentMode) -> Unit,
    onFromDate: (String) -> Unit,
    onToDate: (String) -> Unit,
    onRemarks: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Payment - " + draft.studentName) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft.amount,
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
                        selected = draft.mode == PaymentMode.Cash,
                        onClick = { onMode(PaymentMode.Cash) }
                    )
                    Text("Cash")
                    RadioButton(
                        selected = draft.mode == PaymentMode.Online,
                        onClick = { onMode(PaymentMode.Online) }
                    )
                    Text("Online")
                }
                DatePickerField(draft.fromDate, onFromDate, label = "From date")
                DatePickerField(draft.toDate, onToDate, label = "To date")
                OutlinedTextField(
                    value = draft.remarks,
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
