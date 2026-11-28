package com.dhyanmandir.library.ui.students

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.data.local.entity.Student
import com.dhyanmandir.library.util.Money

@Composable
fun StudentsScreen(
    state: StudentsUiState,
    onQuery: (String) -> Unit,
    onEditStudent: (StudentEditResult) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var editing by remember { mutableStateOf<Pair<Student, StudentEditResult?>?>(null) }
    var deleteTarget by remember { mutableStateOf<Student?>(null) }

    editing?.let { (s, result) ->
        StudentEditDialog(
            student = s,
            initialFromDate = result?.fromDate,
            initialToDate = result?.toDate,
            initialFromTime = result?.fromTime,
            initialToTime = result?.toTime,
            onSave = { updated -> onEditStudent(updated); editing = null },
            onDismiss = { editing = null }
        )
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text("Students", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            OutlinedTextField(
                state.query, onQuery,
                label = { Text("Search students") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
            if (state.students.isEmpty()) {
                Text("No students yet. Add one from the Payment tab.",
                    style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 24.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.students, key = { it.id }) { s ->
                        Card(elevation = CardDefaults.cardElevation(1.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, style = MaterialTheme.typography.titleMedium)
                                    val detail = listOfNotNull(
                                        s.phone,
                                        s.seatNumber?.let { "Seat $it" },
                                        "${Money.format(s.monthlyFee)}/mo"
                                    ).joinToString("  •  ")
                                    if (detail.isNotBlank()) {
                                        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                OutlinedButton(onClick = { editing = s to null }) { Text("Edit") }
                                IconButton(
                                    onClick = { deleteTarget = s },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete student")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmation dialog for delete
        deleteTarget?.let { studentToDelete ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Delete Student") },
                text = { Text("Are you sure you want to delete \"${studentToDelete.name}\"? This cannot be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        deleteTarget = null
                        onDeleteStudent(studentToDelete)
                    }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
                }
            )
        }
    }

    
}
