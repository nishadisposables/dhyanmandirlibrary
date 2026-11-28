package com.dhyanmandir.library.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.dhyanmandir.library.ui.settings.EditableSeatRow
import com.dhyanmandir.library.ui.settings.SettingsViewModel
import com.dhyanmandir.library.ui.settings.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState = SettingsUiState(),
    onBack: () -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (index: Int) -> Unit,
    onRowField: (index: Int, transform: (EditableSeatRow) -> EditableSeatRow) -> Unit,
    onSaveSeatLayout: () -> Unit,
    onClearMessage: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    snackbar: SnackbarHostState,
    settingsViewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = state.title,
            onValueChange = { settingsViewModel.onTitle(it) },
            label = { Text("Title") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.email,
            onValueChange = { settingsViewModel.onEmail(it) },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onAddRow,
                modifier = Modifier.width(100.dp)
            ) {
                Text("Add Row")
            }
        }

        if (state.rows.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                items(state.rows.size) { index ->
                    val row = state.rows[index]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            OutlinedTextField(
                                value = row.rowLabel,
                                onValueChange = { value ->
                                    onRowField(index) { it.copy(rowLabel = value) }
                                },
                                label = { Text("Row Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.seatCount,
                                    onValueChange = { value ->
                                        onRowField(index) { it.copy(seatCount = value) }
                                    },
                                    label = { Text("Seats") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = row.startNumber,
                                    onValueChange = { value ->
                                        onRowField(index) { it.copy(startNumber = value) }
                                    },
                                    label = { Text("Start") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = row.endNumber,
                                    onValueChange = { value ->
                                        onRowField(index) { it.copy(endNumber = value) }
                                    },
                                    label = { Text("End") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { onRemoveRow(state.rows.lastIndex) },
                modifier = Modifier
                    .width(120.dp)
                    .align(Alignment.End)
            ) {
                Text("Remove Last")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onExportBackup,
            modifier = Modifier.width(120.dp).align(Alignment.End)
        ) {
            Text("Export Backup")
        }

        OutlinedButton(
            onClick = onImportBackup,
            modifier = Modifier.width(120.dp).align(Alignment.End)
        ) {
            Text("Import Backup")
        }

        Button(
            onClick = onSaveSeatLayout,
            modifier = Modifier
                .width(120.dp)
                .align(Alignment.End)
        ) {
            Text("Save Layout")
        }

        if (state.message != null) {
            Text(
                text = state.message!!,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}