package com.dhyanmandir.library.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Institute / library profile. Single row ([PROFILE_ID]). Editable from Settings.
 * Backed up to Google Sheets so branding + payment config survive a lost phone.
 */
@Entity(tableName = "library_profile")
data class LibraryProfile(
    @PrimaryKey val id: Int = PROFILE_ID,
    val name: String = "Dhyan Mandir Library",
    val address: String = "Mehda Shahpur",
    val phone: String = "9572989190",
    /** UPI VPA used to build the payment QR, e.g. "library@upi". */
    val upiId: String = "",
    /** WhatsApp dues message template with {placeholders}. */
    val whatsappDuesTemplate: String = DEFAULT_TEMPLATE,
    /** Email of the Google account this profile belongs to. Used for multi-user support. */
    val email: String = ""
) {
    companion object {
        const val PROFILE_ID = 1

        /**
         * Available placeholders: {name} {seat} {paidTo} {days} {amount} {library} {phone} {upi}
         */
        const val DEFAULT_TEMPLATE =
            "Namaste {name} ji,\n\n{library}, {phone}.\n\n" +
                "Aapka seat fee {paidTo} tak bhara hua hai.{daysLine}\n" +
                "Kripya {amount} jama karein. UPI: {upi}\n\nDhanyavaad."
    }
}
