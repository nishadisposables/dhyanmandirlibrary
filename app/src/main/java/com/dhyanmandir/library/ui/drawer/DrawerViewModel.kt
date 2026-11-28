package com.dhyanmandir.library.ui.drawer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class DrawerUiState(
    val name: String = "Dhyan Mandir Library",
    val address: String = "",
    val phone: String = ""
)

/**
 * Backs the navigation drawer header. It tracks library identity.
 */
class DrawerViewModel(
    private val repository: LibraryRepository,
    private val localBackupManager: LocalBackupManager
) : ViewModel() {

    val uiState: StateFlow<DrawerUiState> = repository.observeProfile()
        .map { profile ->
            val p = profile ?: LibraryProfile()
            DrawerUiState(
                name = p.name,
                address = p.address,
                phone = p.phone
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DrawerUiState())
}
