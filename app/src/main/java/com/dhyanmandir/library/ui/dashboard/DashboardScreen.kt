package com.dhyanmandir.library.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.ui.components.AdMobBannerView
import com.dhyanmandir.library.ui.components.StatCard
import com.dhyanmandir.library.ui.theme.LossRed
import com.dhyanmandir.library.ui.theme.ProfitGreen
import com.dhyanmandir.library.util.DateUtils

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onPeriodMode: (PeriodMode) -> Unit,
    onSetMonth: (String) -> Unit,
    onSetYear: (String) -> Unit,
    onLogPayment: (Long?) -> Unit,
    onPostpone: (Long, String, String?) -> Unit,
    onShift: (Long, String, Int) -> Unit,
    onEditStudent: (com.dhyanmandir.library.ui.students.StudentEditResult) -> Unit,
    onSync: () -> Unit,
    onDarkModeToggle: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LibraryHeader(state.profile)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PeriodChip("Month", state.periodMode == PeriodMode.Month) { onPeriodMode(PeriodMode.Month) }
            PeriodChip("Year", state.periodMode == PeriodMode.Year) { onPeriodMode(PeriodMode.Year) }
        }

        Card(elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Local typing state prevents every keystroke from triggering
                // a ViewModel/database query; updates are committed only on Done/Ime action.
                var monthLocal by remember { mutableStateOf(state.month) }
                var yearLocal by remember { mutableStateOf(state.year) }
                LaunchedEffect(state.month) { monthLocal = state.month }
                LaunchedEffect(state.year) { yearLocal = state.year }

                if (state.periodMode == PeriodMode.Month) {
                    OutlinedTextField(
                        value = monthLocal,
                        onValueChange = { newValue: String ->
                            monthLocal = newValue
                        },
                        label = { Text("Month (yyyy-MM)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { onSetMonth(monthLocal) }
                        )
                    )
                } else if (state.periodMode == PeriodMode.Year) {
                    OutlinedTextField(
                        value = yearLocal,
                        onValueChange = { newValue: String ->
                            yearLocal = newValue
                        },
                        label = { Text("Year (yyyy)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { onSetYear(yearLocal) }
                        )
                    )
                }
                val periodLabel = when (state.periodMode) {
                    PeriodMode.Month -> DateUtils.monthLabel(state.month)
                    PeriodMode.Year -> state.year
                }
                Text("Period: $periodLabel", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Net ${if (state.net >= 0) "Profit" else "Loss"}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Rs. " + String.format("%,.2f", state.net),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (state.net >= 0) ProfitGreen else LossRed
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Income", "Rs. " + fmt(state.income), Modifier.weight(1f), ProfitGreen)
            StatCard("Expense", "Rs. " + fmt(state.expense), Modifier.weight(1f), LossRed)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Students", "${state.studentCount}", Modifier.weight(1f))
            StatCard("Dues Today", "${state.dueCount}", Modifier.weight(1f), Color(0xFFF9A825))
        }

        Spacer(Modifier.height(16.dp))

        // Seat layout grid section
        SeatGridSection(
            seatRows = state.seatRows,
            occupants = state.seatOccupants,
            profile = state.profile,
            onLogPayment = onLogPayment,
            onPostpone = onPostpone,
            onShift = onShift,
            onEditStudent = onEditStudent
        )

        Spacer(Modifier.height(16.dp))

        // AdMob banner at bottom of screen
        AdMobBannerView()
    }
}

private fun fmt(v: Double): String = String.format("%,.2f", v)

@Composable
fun LibraryHeader(profile: LibraryProfile) {
    Column {
        Text(profile.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text("${profile.address}  •  ${profile.phone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PeriodChip(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Text(label, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}


