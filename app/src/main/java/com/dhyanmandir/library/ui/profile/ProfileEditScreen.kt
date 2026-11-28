package com.dhyanmandir.library.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Dedicated screen for editing the library profile (name, address, phone, UPI id and
 * the WhatsApp dues template). Reached from the navigation drawer's "Profile Edit".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onAddress: (String) -> Unit,
    onPhone: (String) -> Unit,
    onUpi: (String) -> Unit,
    onTemplate: (String) -> Unit,
    onSave: () -> Unit,
    onClearMessage: () -> Unit,
    snackbar: SnackbarHostState
) {
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); onClearMessage() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile Edit") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Library details used across the app, in the payment QR and in WhatsApp dues messages.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                state.name, onName,
                label = { Text("Library name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                state.address, onAddress,
                label = { Text("Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                state.phone, onPhone,
                label = { Text("Phone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                state.upiId, onUpi,
                label = { Text("UPI ID (for payment QR)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                state.template, onTemplate,
                label = { Text("WhatsApp dues message") },
                supportingText = { Text("Placeholders: {name} {seat} {paidTo} {daysLine} {library} {phone} {upi}") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save Profile") }
        }
    }
}
