package com.dhyanmandir.library.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores the Google Sheets credentials (service-account JSON + Spreadsheet ID) in an
 * encrypted [SharedPreferences] file backed by the Android Keystore.
 *
 * The service-account JSON is pasted whole by the user; we keep it verbatim and also
 * pre-parse the two fields the app needs ([clientEmail], [privateKey]) so the auth layer
 * never has to re-parse. Credentials are optional: the app is fully usable offline
 * without them, and the user can fill them in later.
 */
class SheetsCredentialStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "sheets_credentials",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    val isConfigured: Boolean
        get() = !spreadsheetId.isNullOrBlank() && !privateKey.isNullOrBlank() && !clientEmail.isNullOrBlank()

    var spreadsheetId: String?
        get() = prefs.getString(KEY_SPREADSHEET_ID, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_SPREADSHEET_ID, value).apply()

    var clientEmail: String?
        get() = prefs.getString(KEY_CLIENT_EMAIL, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_CLIENT_EMAIL, value).apply()

    var privateKey: String?
        get() = prefs.getString(KEY_PRIVATE_KEY, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_PRIVATE_KEY, value).apply()

    /** Raw pasted JSON, kept for completeness / re-parsing on demand. */
    var rawJson: String?
        get() = prefs.getString(KEY_RAW_JSON, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_RAW_JSON, value).apply()

    /** Last successful sync timestamp (epoch millis), shown on the Dashboard banner. */
    var lastSyncMillis: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC, value).apply()

    var lastSyncError: String?
        get() = prefs.getString(KEY_LAST_ERROR, null)
        set(value) = prefs.edit().putString(KEY_LAST_ERROR, value).apply()

    /**
     * Accepts a pasted service-account JSON document, extracts the required fields, and
     * persists everything. Returns true if the JSON contained a usable key + email.
     */
    fun configureFromJson(spreadsheetId: String, json: String): Boolean {
        val parsed = ServiceAccountJson.parse(json)
        this.spreadsheetId = spreadsheetId.trim()
        this.rawJson = json.trim()
        this.clientEmail = parsed?.email
        this.privateKey = parsed?.privateKey
        this.lastSyncError = null
        return parsed != null
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_SPREADSHEET_ID = "spreadsheet_id"
        const val KEY_CLIENT_EMAIL = "client_email"
        const val KEY_PRIVATE_KEY = "private_key"
        const val KEY_RAW_JSON = "raw_json"
        const val KEY_LAST_SYNC = "last_sync"
        const val KEY_LAST_ERROR = "last_error"
    }
}

/** Parsed fields from a Google service-account JSON key file. */
data class ServiceAccountCredentials(val email: String, val privateKey: String)

/** Minimal parser for the service-account JSON using the bundled org.json library. */
object ServiceAccountJson {
    fun parse(json: String): ServiceAccountCredentials? = try {
        val obj = org.json.JSONObject(json)
        val email = obj.optString("client_email")
        val key = obj.optString("private_key")
        if (email.isNotBlank() && key.isNotBlank()) {
            ServiceAccountCredentials(email, key)
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }
}
