package com.dhyanmandir.library.ui.students

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.entity.Student
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.ui.components.TimePickerField

/** Result of editing a student, optionally including payment period dates and times. */
data class StudentEditResult(
    val student: Student,
    val fromDate: String? = null,
    val toDate: String? = null,
    val fromTime: String? = null,
    val toTime: String? = null
)

/** Edit name / phone / seat / monthly fee / payment dates and times for an existing student. */
@Composable
fun StudentEditDialog(
    student: Student,
    initialFromDate: String? = null,
    initialToDate: String? = null,
    initialFromTime: String? = null,
    initialToTime: String? = null,
    onSave: (StudentEditResult) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(student.name) }
    var phone by remember { mutableStateOf(student.phone.orEmpty()) }
    var seat by remember { mutableStateOf(student.seatNumber.orEmpty()) }
    var fee by remember { mutableStateOf(formatFeeForInput(student.monthlyFee)) }
    var feeError by remember { mutableStateOf<String?>(null) }
    var fromDate by remember { mutableStateOf(initialFromDate.orEmpty()) }
    var toDate by remember { mutableStateOf(initialToDate.orEmpty()) }
    var fromTime by remember { mutableStateOf(initialFromTime.orEmpty()) }
    var toTime by remember { mutableStateOf(initialToTime.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(seat, { seat = it.filter(Char::isDigit) }, label = { Text("Seat number (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    fee,
                    { value ->
                        val cleaned = buildString {
                            var seenDot = false
                            value.forEach { c ->
                                when {
                                    c.isDigit() -> append(c)
                                    c == '.' && !seenDot -> { seenDot = true; append(c) }
                                }
                            }
                        }
                        fee = cleaned.take(9)
                        feeError = null
                    },
                    label = { Text("Monthly fee (Rs.)") },
                    singleLine = true,
                    isError = feeError != null,
                    supportingText = {
                        Text(feeError ?: "Seat fee for one month")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(fromDate, { fromDate = it }, label = "Paid from date (optional)")
                DatePickerField(toDate, { toDate = it }, label = "Paid to date (optional)")
                TimePickerField(fromTime, { fromTime = it }, label = "From time (optional)")
                TimePickerField(toTime, { toTime = it }, label = "To time (optional)")
                Text("Payment history is always preserved when the seat changes.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedFee = fee.toDoubleOrNull()
                    if (parsedFee == null || parsedFee <= 0.0) {
                        feeError = "Enter a fee greater than 0"
                        return@TextButton
                    }
                    onSave(
                        StudentEditResult(
                            student = student.copy(
                                name = name.trim().ifBlank { student.name },
                                phone = phone.trim().ifBlank { null },
                                seatNumber = seat.trim().ifBlank { null },
                                monthlyFee = parsedFee
                            ),
                            fromDate = fromDate.trim().ifBlank { null },
                            toDate = toDate.trim().ifBlank { null },
                            fromTime = fromTime.trim().ifBlank { null },
                            toTime = toTime.trim().ifBlank { null }
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Render a fee for the text field: whole numbers lose the ".0", others keep two decimals. */
private fun formatFeeForInput(fee: Double): String =
    if (fee == fee.toLong().toDouble()) fee.toLong().toString() else String.format("%.2f", fee)
