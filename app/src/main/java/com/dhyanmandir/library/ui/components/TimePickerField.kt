package com.dhyanmandir.library.ui.components


import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.dhyanmandir.library.util.DateUtils

/** Time field showing HH:mm that opens a custom time picker dialog.
 * The underlying model stays an ISO HH:mm string; the picker is the only way
 * times are entered (replaces free-text time inputs).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    isoTime: String,
    onTimeSelected: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = if (isoTime.isNotEmpty()) isoTime else "00:00",
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            singleLine = true,
            enabled = false,
            trailingIcon = { Icon(Icons.Filled.AccessTime, contentDescription = "Pick time") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPicker = true }
        )
    }

    if (showPicker) {
        val parts = isoTime.split(":")
        var hour by remember { mutableStateOf(parts.getOrNull(0)?.toIntOrNull() ?: 0) }
        var minute by remember { mutableStateOf(parts.getOrNull(1)?.toIntOrNull() ?: 0) }

        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Select Time", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hour", style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = hour.toString(),
                            onValueChange = { hour = it.toIntOrNull() ?: 0 },
                            label = { Text("Hour") },
                            modifier = Modifier.width(100.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = VisualTransformation.None
                        )
                        Text("Minute", style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = minute.toString(),
                            onValueChange = { minute = it.toIntOrNull() ?: 0 },
                            label = { Text("Minute") },
                            modifier = Modifier.width(100.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = VisualTransformation.None
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val validHour = hour.coerceIn(0, 23)
                        val validMinute = minute.coerceIn(0, 59)
                        val timeStr = String.format("%02d:%02d", validHour, validMinute)
                        onTimeSelected(timeStr)
                        showPicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        )
    }
}