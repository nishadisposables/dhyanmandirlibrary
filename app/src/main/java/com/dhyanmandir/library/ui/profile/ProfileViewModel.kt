package com.dhyanmandir.library.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

/** Editable state of the library profile form. */
data class ProfileUiState(
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val upiId: String = "",
    val template: String = "",
    val loaded: Boolean = false,
    val message: String? = null
)

/**
 * Backs the Profile Edit screen. Loads the current [LibraryProfile] from the database
 * and persists edits, then triggers a background backup to Google Sheets.
 */
class ProfileViewModel(
    private val repository: LibraryRepository,
    private val driveManager: LocalBackupManager,
    private val sheetsSyncManager: SheetsSyncManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    /** The persisted profile, used to restore the form after an external change. */
    val profile: StateFlow<LibraryProfile> = repository.observeProfile()
        .map { it ?: LibraryProfile() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryProfile())

    init {
        viewModelScope.launch {
            val p = repository.getProfile() ?: LibraryProfile()
            _uiState.value = ProfileUiState(
                name = p.name,
                address = p.address,
                phone = p.phone,
                upiId = p.upiId,
                template = p.whatsappDuesTemplate,
                loaded = true
            )
        }
    }

    fun onName(v: String) { _uiState.value = _uiState.value.copy(name = v) }
    fun onAddress(v: String) { _uiState.value = _uiState.value.copy(address = v) }
    fun onPhone(v: String) { _uiState.value = _uiState.value.copy(phone = v) }
    fun onUpi(v: String) { _uiState.value = _uiState.value.copy(upiId = v) }
    fun onTemplate(v: String) { _uiState.value = _uiState.value.copy(template = v) }
    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }

    private fun triggerSync() {
        viewModelScope.launch {
            try {
                driveManager.exportBackup()
                sheetsSyncManager.autoBackupIfConfigured()
            } catch (e: Exception) { }
        }
    }

    /** Persist the profile, then kick off a cloud backup. */
    fun saveProfile() {
        viewModelScope.launch {
            val s = _uiState.value
            val current = repository.getProfile() ?: LibraryProfile()
            val updated = current.copy(
                name = s.name.trim().ifBlank { current.name },
                address = s.address.trim(),
                phone = s.phone.trim(),
                upiId = s.upiId.trim(),
                whatsappDuesTemplate = s.template
            )
            repository.saveProfile(updated)
            triggerSync()
            _uiState.value = _uiState.value.copy(message = "Library profile saved")
        }
    }
}
