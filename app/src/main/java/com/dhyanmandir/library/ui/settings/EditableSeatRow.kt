package com.dhyanmandir.library.ui.settings

/**
 * Editable view model for a seat row used in the Settings screen.
 * Numeric fields are stored as String to allow truly empty input (backspace clears field).
 * Conversion to Int happens only at save time in SettingsViewModel.
 */
data class EditableSeatRow(
    val id: Long = 0,
    val rowLabel: String = "",
    val seatCount: String = "",
    val startNumber: String = "",
    val endNumber: String = ""
)