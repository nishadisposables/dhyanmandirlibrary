package com.dhyanmandir.library.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val title: String = "",
    val email: String = "",
    val rows: List<EditableSeatRow> = emptyList(),
    val message: String? = null,
    val lastBackupMillis: Long = 0L
)

class SettingsViewModel(
    private val repository: LibraryRepository,
    private val localBackupManager: LocalBackupManager,
    private val sheetsSyncManager: SheetsSyncManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    fun onTitle(value: String) {
        _uiState.value = _uiState.value.copy(title = value)
    }

    fun onEmail(value: String) {
        _uiState.value = _uiState.value.copy(email = value)
    }

    fun exportBackup() {
        viewModelScope.launch {
            val uri = localBackupManager.exportBackup()
            if (uri != null) {
                localBackupManager.setLastBackupTimestamp(System.currentTimeMillis())
                _uiState.value = _uiState.value.copy(message = "Backup exported")
            } else {
                _uiState.value = _uiState.value.copy(message = "Export failed")
            }
        }
    }

    fun importBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val ok = localBackupManager.importBackup(uri)
            if (ok) {
                localBackupManager.setLastBackupTimestamp(System.currentTimeMillis())
                _uiState.value = _uiState.value.copy(message = "Backup imported")
            } else {
                _uiState.value = _uiState.value.copy(message = "Import failed")
            }
        }
    }

    fun getLastBackupTimestamp(): Long = localBackupManager.getLastBackupTimestamp()

    fun addRow() {
        viewModelScope.launch {
            val current = _uiState.value.rows
            val next = current.toMutableList().apply {
                add(EditableSeatRow(seatCount = "0", startNumber = (current.size + 1).toString(), endNumber = (current.size + 10).toString()))
            }
            _uiState.value = _uiState.value.copy(rows = next)
            val rows = _uiState.value.rows.mapIndexed { index, r ->
                com.dhyanmandir.library.data.local.entity.SeatRow(
                    id = r.id,
                    rowIndex = index,
                    rowLabel = r.rowLabel.orEmpty(),
                    seatCount = r.seatCount.toIntOrNull() ?: 0,
                    startNumber = r.startNumber.toIntOrNull() ?: 0,
                    endNumber = r.endNumber.toIntOrNull() ?: 0
                )
            }
            repository.replaceSeatRows(rows)
            triggerSync()
            _uiState.value = _uiState.value.copy(message = "Seat layout saved")
        }
    }

    fun removeRow(index: Int) {
        val current = _uiState.value.rows.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
        }
        _uiState.value = _uiState.value.copy(rows = current)
    }

    fun updateRow(index: Int, transform: (EditableSeatRow) -> EditableSeatRow) {
        val current = _uiState.value.rows.toMutableList()
        if (index in current.indices) {
            current[index] = transform(current[index])
        }
        _uiState.value = _uiState.value.copy(rows = current)
    }

    fun saveSeatLayout() {
        viewModelScope.launch {
            val rows = _uiState.value.rows.mapIndexed { index, r ->
                com.dhyanmandir.library.data.local.entity.SeatRow(
                    id = r.id,
                    rowIndex = index,
                    rowLabel = r.rowLabel.orEmpty(),
                    seatCount = r.seatCount.toIntOrNull() ?: 0,
                    startNumber = r.startNumber.toIntOrNull() ?: 0,
                    endNumber = r.endNumber.toIntOrNull() ?: 0
                )
            }
            repository.replaceSeatRows(rows)
            triggerSync()
            _uiState.value = _uiState.value.copy(message = "Seat layout saved")
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun triggerSync() {
        viewModelScope.launch {
            try {
                sheetsSyncManager.autoBackupIfConfigured()
            } catch (e: Exception) {
                // ignore for auto-sync
            }
        }
    }
}
