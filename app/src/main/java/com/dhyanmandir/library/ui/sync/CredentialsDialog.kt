package com.dhyanmandir.library.ui.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/**
 * Optional Google Sheets setup dialog. Appears on start but can be dismissed
 * ("Fill later"); the app stays fully usable offline without credentials.
 */
@Composable
fun CredentialsDialog(
    initialSpreadsheetId: String?,
    onSave: (spreadsheetId: String, serviceAccountJson: String) -> Unit,
    onDismiss: () -> Unit
) {
    var spreadsheetId by remember { mutableStateOf(initialSpreadsheetId.orEmpty()) }
    var json by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Google Sheets Backup (optional)") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Auto-backup your data to Google Sheets so it can be restored if this " +
                        "phone is lost or damaged. You can fill this in later from the Dashboard.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = spreadsheetId,
                    onValueChange = { spreadsheetId = it },
                    label = { Text("Spreadsheet ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = json,
                    onValueChange = { json = it },
                    label = { Text("Service Account JSON") },
                    placeholder = { Text("Paste the full .json key here") },
                    singleLine = false,
                    maxLines = 6,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Share your spreadsheet with the service account's client_email as an Editor.",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(spreadsheetId.trim(), json.trim()) },
                enabled = spreadsheetId.isNotBlank() && json.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fill later") }
        }
    )
}
