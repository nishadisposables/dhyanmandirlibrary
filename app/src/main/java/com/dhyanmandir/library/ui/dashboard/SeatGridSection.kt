package com.dhyanmandir.library.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.dao.StudentWithPaidTo
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.local.entity.SeatRow
import com.dhyanmandir.library.ui.components.DatePickerField
import com.dhyanmandir.library.ui.students.StudentEditDialog
import com.dhyanmandir.library.ui.students.StudentEditResult
import com.dhyanmandir.library.ui.theme.AmberDue
import com.dhyanmandir.library.ui.theme.DueYellow
import com.dhyanmandir.library.ui.theme.PaidGreen
import com.dhyanmandir.library.ui.theme.PartialDue
import com.dhyanmandir.library.util.DateUtils
import com.dhyanmandir.library.util.DueCalculator
import com.dhyanmandir.library.util.FeeStatus
import com.dhyanmandir.library.util.Money
import com.dhyanmandir.library.util.SeatScheme

private val VacantGreen = Color(0xFF2E7D32)
private val OccupiedRed = Color(0xFFC62828)

/** Effective due date for an occupant: max(paid-to, postponed). */
private fun effectiveDue(o: StudentWithPaidTo): String? {
    val paidTo = o.lastTo
    val postponed = o.postponedDate
    return when {
        paidTo == null && postponed == null -> null
        paidTo == null -> postponed
        postponed == null -> paidTo
        else -> if (postponed > paidTo) postponed else paidTo
    }
}

/** True when the seat is overdue OR due within 7 days. */
private fun isDueSoon(o: StudentWithPaidTo): Boolean {
    val due = effectiveDue(o) ?: return true // never paid = due now
    val days = DateUtils.daysOverdue(due)
    return days >= -7 // overdue (>=0) or within next 7 days (negative but close)
}

/** Fee position for an occupant: how much of their seat fee is still outstanding. */
private fun feeStatus(o: StudentWithPaidTo): FeeStatus =
    DueCalculator.calculate(
        monthlyFee = o.student.monthlyFee,
        totalPaid = o.totalPaid,
        fromDate = o.firstFrom,
        toDate = o.lastTo
    )

@Composable
fun SeatGridSection(
    seatRows: List<SeatRow>,
    occupants: List<StudentWithPaidTo>,
    profile: LibraryProfile,
    onLogPayment: (studentId: Long?) -> Unit,
    onPostpone: (studentId: Long, String, String?) -> Unit,
    onShift: (studentId: Long, String, Int) -> Unit,
    onEditStudent: (com.dhyanmandir.library.ui.students.StudentEditResult) -> Unit,
    preventDoubleOccupancy: Boolean = true
) {
    if (seatRows.isEmpty()) {
        Card(elevation = CardDefaults.cardElevation(2.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Seat Layout", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "No seat layout defined yet. Open Settings -> Seat Layout to add rows.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    var editingOccupant by remember { mutableStateOf<StudentWithPaidTo?>(null) }

    // Index occupants by seat number for O(1) lookup.
    val bySeat = occupants.groupBy { it.student.seatNumber?.toIntOrNull() ?: Int.MIN_VALUE }

    var selectedSeat by remember { mutableStateOf<Int?>(null) }

    Card(elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Seat Map", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Legend()

            SeatScheme.seatsByRow(seatRows).forEach { (row, seats) ->
                Spacer(Modifier.height(10.dp))
                Text(
                    buildString {
                        append(row.rowLabel?.takeIf { it.isNotBlank() } ?: "Row ${row.rowIndex}")
                        append(" (${row.startNumber} - ${row.endNumber})")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(seats.size) { idx ->
                        val seat = seats[idx]
                        val occ = bySeat[seat.number]?.firstOrNull()
                        val color = when {
                            occ == null -> VacantGreen
                            isDueSoon(occ) -> AmberDue
                            feeStatus(occ).isPartPaid -> PartialDue
                            else -> OccupiedRed
                        }
                        SeatDot(number = seat.number, color = color) { selectedSeat = seat.number }
                    }
                }
            }
        }
    }

    selectedSeat?.let { seatNo ->
        val occ = bySeat[seatNo]?.firstOrNull()
        SeatDetailDialog(
            seatNumber = seatNo,
            occupant = occ,
            onDismiss = { selectedSeat = null },
            onLogPayment = { onLogPayment(occ?.student?.id); selectedSeat = null },
            onPostpone = { studentId, iso, remarks -> occ?.let { onPostpone(it.student.id, iso, remarks) }; selectedSeat = null },
            onShift = { target -> occ?.let { onShift(it.student.id, it.student.name, target) }; selectedSeat = null },
            onEdit = { occ?.let { editingOccupant = it }; selectedSeat = null },
            allSeatNumbers = SeatScheme.allSeatNumbers(seatRows),
            occupiedSeats = occupants.mapNotNull { it.student.seatNumber?.toIntOrNull() }.toSet(),
            preventDoubleOccupancy = preventDoubleOccupancy
        )
    }

    
        editingOccupant?.let { occ ->
        val s = occ.student
        StudentEditDialog(
            student = s,
            initialFromDate = occ.firstFrom,
            initialToDate = occ.lastTo,
            initialFromTime = null,
            initialToTime = null,
            onSave = { result ->
                onEditStudent(
                    StudentEditResult(
                        student = result.student,
                        fromDate = result.fromDate,
                        toDate = result.toDate,
                        fromTime = result.fromTime,
                        toTime = result.toTime
                    )
                )
                editingOccupant = null
            },
            onDismiss = { editingOccupant = null }
        )
    }
}

@Composable
fun Legend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LegendItem(VacantGreen, "Vacant")
        LegendItem(OccupiedRed, "Occupied")
        LegendItem(AmberDue, "Due soon / Overdue")
        LegendItem(PartialDue, "Partial due")
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SeatDot(number: Int, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(color)
                .clickable { onClick() }
        )
        Spacer(Modifier.height(2.dp))
        Text("$number", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SeatDetailDialog(
    seatNumber: Int,
    occupant: StudentWithPaidTo?,
    onDismiss: () -> Unit,
    onLogPayment: () -> Unit,
    onPostpone: (Long, String, String?) -> Unit,
    onShift: (Int) -> Unit,
    onEdit: () -> Unit,
    allSeatNumbers: List<Int>,
    occupiedSeats: Set<Int>,
    preventDoubleOccupancy: Boolean = true
) {
    var showShift by remember { mutableStateOf(false) }
    var showPostpone by remember { mutableStateOf(false) }
    var postponeDate by remember { mutableStateOf(DateUtils.plusOneMonth(DateUtils.todayIso())) }
    var postponeRemarks by remember { mutableStateOf("") }
    var shiftTarget by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seat $seatNumber") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (occupant == null) {
                    Text("Status: Vacant", color = VacantGreen, style = MaterialTheme.typography.titleMedium)
                    Text("This seat is free.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    val o = occupant
                    val due = effectiveDue(o)
                    val overdue = due == null || DateUtils.daysOverdue(due) >= 0
                    Text(
                        "Status: ${if (overdue) "Overdue" else "Occupied"}",
                        color = if (overdue) AmberDue else OccupiedRed,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("Student: ${o.student.name}", style = MaterialTheme.typography.bodyMedium)
                    o.student.phone?.let { Text("Phone: $it", style = MaterialTheme.typography.bodyMedium) }
                    val from = o.lastTo?.let { DateUtils.plusOneMonth(it) }
                    Text(
                        "Occupied from: ${from?.let { DateUtils.display(it) } ?: "->"}  ->  " +
                            "Paid to: ${due?.let { DateUtils.display(it) } ?: "Not paid"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val fee = feeStatus(o)
                    Text(
                        "Monthly fee: ${Money.format(fee.monthlyFee)}  -  Paid: ${Money.format(fee.totalPaid)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    when {
                        fee.shortfall <= 0.0 -> {
                            // Fully paid
                            Text(
                                "Paid in full",
                                color = PaidGreen,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        fee.isPartPaid -> {
                            // Partial payment - paid something but still owe
                            Text(
                                "Partial: Due ${Money.format(fee.shortfall)}",
                                color = PartialDue,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        else -> {
                            // No payment yet - normal due
                            Text(
                                "Due: ${Money.format(fee.dueAmount)}",
                                color = AmberDue,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    if (showPostpone) {
                        DatePickerField(postponeDate, { postponeDate = it }, label = "New due date")
                        OutlinedTextField(postponeRemarks, { postponeRemarks = it }, label = { Text("Remarks (optional)") })
                    }
                    if (showShift) {
                        // Compute current occupant's seat (if any) to allow self-shift
                        val currentOccupantSeat = occupant?.student?.seatNumber?.toIntOrNull()
                        // Vacant seats = all seats minus occupied ones (excluding current occupant's seat if they're already there)
                        val vacantSeats = if (preventDoubleOccupancy) {
                            allSeatNumbers.filterNot { it in occupiedSeats && it != currentOccupantSeat }
                        } else {
                            allSeatNumbers.filterNot { it in occupiedSeats }
                        }

                        OutlinedTextField(
                            shiftTarget, { shiftTarget = it.filter(Char::isDigit) },
                            label = { Text("Target seat number") }, singleLine = true
                        )
                        Text(
                            "Vacant: " + vacantSeats.joinToString(", "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (occupant == null) {
                TextButton(onClick = onLogPayment) { Text("Log Payment") }
            } else if (showPostpone) {
                TextButton(onClick = { onPostpone(occupant?.student?.id ?: 0L, postponeDate, postponeRemarks.ifBlank { null }) }) { Text("Save") }
            } else if (showShift) {
                TextButton(onClick = { shiftTarget.toIntOrNull()?.let(onShift) }) { Text("Shift") }
            } else {
                TextButton(onClick = onLogPayment) { Text("Log Payment") }
            }
        },
        dismissButton = {
            Row {
                if (occupant != null && !showPostpone && !showShift) {
                    TextButton(onClick = { showPostpone = true }) { Text("Postpone") }
                    TextButton(onClick = { showShift = true }) { Text("Shift") }
                    TextButton(onClick = onEdit) { Text("Edit") }
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )

}




