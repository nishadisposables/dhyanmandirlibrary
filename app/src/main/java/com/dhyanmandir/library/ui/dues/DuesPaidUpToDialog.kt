package com.dhyanmandir.library.ui.dues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.ui.components.DatePickerField

/**
 * Quick "paid up to" editor. Only the end date of the student's latest payment is
 * changed, because that date is what drives the dues list.
 */
@Composable
fun DuesPaidUpToDialog(
    state: DuesPaidUpToState,
    onPaidUpTo: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update paid up to - " + state.studentName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Set the date this student's seat fee is paid up to. " +
                        "A future date clears the dues.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DatePickerField(state.paidUpTo, onPaidUpTo, label = "Paid up to")
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Update") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
