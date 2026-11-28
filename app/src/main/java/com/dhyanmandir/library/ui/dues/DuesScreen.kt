package com.dhyanmandir.library.ui.dues

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.dao.DueStudentRow
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.ui.theme.AmberDue
import com.dhyanmandir.library.ui.theme.LossRed
import com.dhyanmandir.library.util.DateUtils
import com.dhyanmandir.library.util.DueCalculator
import com.dhyanmandir.library.util.Money
import com.dhyanmandir.library.util.WhatsAppHelper

@Composable
fun DuesScreen(
    state: DuesUiState,
    dueStudents: List<DueStudentRow>,
    profile: com.dhyanmandir.library.data.local.entity.LibraryProfile,
    onMarkPaid: (DueStudentRow) -> Unit,
    onOpenPostpone: (DueStudentRow) -> Unit,
    onPostponeDate: (String) -> Unit,
    onPostponeRemarks: (String) -> Unit,
    onConfirmPostpone: () -> Unit,
    onDismissPostpone: () -> Unit,
    onOpenReply: (DueStudentRow) -> Unit,
    onSaveReply: () -> Unit,
    onReplyDraft: (String) -> Unit,
    onDismissReply: () -> Unit,
    onSendQr: (DueStudentRow, Double) -> Unit,
    onClearMessage: () -> Unit,
    onOpenDuesEdit: (DueStudentRow) -> Unit,
    onDuesEditAmount: (String) -> Unit,
    onDuesEditMode: (PaymentMode) -> Unit,
    onDuesEditFromDate: (String) -> Unit,
    onDuesEditToDate: (String) -> Unit,
    onDuesEditFromTime: (String) -> Unit,
    onDuesEditToTime: (String) -> Unit,
    onDuesEditRemarks: (String) -> Unit,
    onSaveDuesEdit: () -> Unit,
    onDismissDuesEdit: () -> Unit,
    onOpenPaidUpTo: (DueStudentRow) -> Unit,
    onPaidUpTo: (String) -> Unit,
    onSavePaidUpTo: () -> Unit,
    onDismissPaidUpTo: () -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    var qrAmount by remember { mutableStateOf("") }
    var qrTarget by remember { mutableStateOf<DueStudentRow?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); onClearMessage() }
    }

    state.postpone?.let { dialog ->
        AlertDialog(
            onDismissRequest = onDismissPostpone,
            title = { Text("Postpone ${dialog.row.student.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DatePickerField(dialog.newDate, onPostponeDate, label = "New reminder date")
                    OutlinedTextField(dialog.remarks, onPostponeRemarks, label = { Text("Remarks (optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = onConfirmPostpone) { Text("Postpone") } },
            dismissButton = { TextButton(onClick = onDismissPostpone) { Text("Cancel") } }
        )
    }

    state.reply?.let { dialog ->
        AlertDialog(
            onDismissRequest = onDismissReply,
            title = { Text("Reply from ${dialog.studentName}") },
            text = {
                OutlinedTextField(dialog.draft, onReplyDraft, label = { Text("Save the student's reply / notes") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = { TextButton(onClick = onSaveReply) { Text("Save Reply") } },
            dismissButton = { TextButton(onClick = onDismissReply) { Text("Cancel") } }
        )
    }

    qrTarget?.let { row ->
        AlertDialog(
            onDismissRequest = { qrTarget = null },
            title = { Text("Send payment QR — ${row.student.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profile.upiId.isBlank()) {
                        Text("Set your UPI ID in Settings → Library Profile to use payment QR codes.",
                            style = MaterialTheme.typography.bodyMedium, color = LossRed)
                    } else {
                        Text("Enter the amount due. A UPI QR + dues message is sent to WhatsApp.",
                            style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(qrAmount, { qrAmount = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Amount (Rs.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = profile.upiId.isNotBlank() && (qrAmount.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        onSendQr(row, qrAmount.toDoubleOrNull() ?: 0.0)
                        qrTarget = null; qrAmount = ""
                    }
                ) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { qrTarget = null; qrAmount = "" }) { Text("Cancel") } }
        )
    }

    state.duesEdit?.let { edit ->
        DuesEditDialog(
            state = edit,
            onAmount = onDuesEditAmount,
            onMode = onDuesEditMode,
            onFromDate = onDuesEditFromDate,
            onToDate = onDuesEditToDate,
            onFromTime = onDuesEditFromTime,
            onToTime = onDuesEditToTime,
            onRemarks = onDuesEditRemarks,
            onSave = onSaveDuesEdit,
            onDismiss = onDismissDuesEdit
        )
    }

    state.paidUpTo?.let { paid ->
        DuesPaidUpToDialog(
            state = paid,
            onPaidUpTo = onPaidUpTo,
            onSave = onSavePaidUpTo,
            onDismiss = onDismissPaidUpTo
        )
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Dues", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        if (dueStudents.isEmpty()) {
            Text("No pending dues. All students are up to date.",
                style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 24.dp))
        } else {
            LazyColumn(
                Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dueStudents, key = { it.student.id }) { row ->
                    DueCard(
                        row = row,
                        onPaid = { onMarkPaid(row) },
                        onPostpone = { onOpenPostpone(row) },
                        onWhatsApp = {
                            val days = row.lastTo?.let { DateUtils.daysOverdue(it) } ?: 0L
                            val msg = WhatsAppHelper.renderTemplate(
                                profile.whatsappDuesTemplate, row.student, profile, row.lastTo, days
                            )
                            val ok = WhatsAppHelper.openDuesChat(
                                context, row.student, msg, profile.phone
                            )
                            if (!ok) Toast.makeText(context, "WhatsApp not found on this device", Toast.LENGTH_LONG).show()
                        },
                        onSendQr = { qrTarget = row },
                        onReply = { onOpenReply(row) },
                        onEdit = { onOpenDuesEdit(row) },
                        onPaidUpTo = { onOpenPaidUpTo(row) }
                    )
                }
            }
        }
    }
}
@Composable
private fun DueCard(
    row: DueStudentRow,
    onPaid: () -> Unit,
    onPostpone: () -> Unit,
    onWhatsApp: () -> Unit,
    onSendQr: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onPaidUpTo: () -> Unit
) {
    Card(elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.student.name, style = MaterialTheme.typography.titleMedium)
                    val paidTo = if (row.lastTo.isNullOrBlank()) "No payment yet" else "Paid up to ${DateUtils.display(row.lastTo)}"
                    Text(paidTo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val overdue = row.lastTo?.let { DateUtils.daysOverdue(it) } ?: 0L
                    if (overdue > 0) {
                        Text("$overdue day(s) overdue", style = MaterialTheme.typography.bodyMedium, color = AmberDue)
                    val shortfall = DueCalculator.calculate(
                        row.student.monthlyFee, row.totalPaid, row.firstFrom, row.lastTo
                    ).shortfall
                    if (shortfall > 0) {
                        Text("Short by Rs. ${Money.format(shortfall)}", style = MaterialTheme.typography.bodySmall, color = LossRed)
                    }
                    }
                }
                IconButton(onClick = onWhatsApp) {
                    Icon(Icons.Filled.Chat, contentDescription = "WhatsApp", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit dues", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onSendQr) {
                    Icon(Icons.Filled.QrCode, contentDescription = "Send payment QR", tint = MaterialTheme.colorScheme.primary)
                }
            }
            row.student.phone?.let {
                Text("Phone: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPaid, modifier = Modifier.weight(1f)) { Text("Mark Paid") }
                OutlinedButton(onClick = onPostpone, modifier = Modifier.weight(1f)) { Text("Postpone") }
                OutlinedButton(onClick = onReply, modifier = Modifier.weight(1f)) { Text("Reply") }
            }
            OutlinedButton(onClick = onPaidUpTo, modifier = Modifier.fillMaxWidth()) {
                Text("Update Paid-up-to")
            }
        }
    }
}

