package com.dhyanmandir.library.sync

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Thin wrapper over the Google Sheets v4 REST API using OkHttp. */
class SheetsApiClient(
    private val auth: SheetsAuth,
    private val spreadsheetIdProvider: () -> String?,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private fun baseUrl(): String {
        val id = spreadsheetIdProvider() ?: error("Spreadsheet ID not configured")
        return "https://sheets.googleapis.com/v4/spreadsheets/${URLEncoder.encode(id, "UTF-8")}"
    }

    /** Ensure the data tabs exist, creating only those that are missing (idempotent). */
    fun ensureSheetsExist(tabs: List<String>) {
        val existing = existingSheetTitles()
        val missing = tabs.filterNot { it in existing }
        if (missing.isEmpty()) return

        val requests = JSONArray()
        missing.forEach { tab ->
            requests.put(
                JSONObject().put("addSheet", JSONObject().put("properties", JSONObject().put("title", tab)))
            )
        }
        val payload = JSONObject().put("requests", requests)
        val request = authorizedRequest("${baseUrl()}:batchUpdate")
            .post(payload.toString().toRequestBody(JSON))
            .build()
        execute(request)
    }

    /** Current sheet/tab titles in the spreadsheet (empty when none readable). */
    private fun existingSheetTitles(): List<String> {
        val request = authorizedRequest("${baseUrl()}?fields=sheets.properties.title").get().build()
        val body = execute(request)
        val arr = JSONObject(body).optJSONArray("sheets") ?: return emptyList()
        val titles = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val props = arr.getJSONObject(i).optJSONObject("properties") ?: continue
            props.optString("title").takeIf { it.isNotBlank() }?.let { titles.add(it) }
        }
        return titles
    }

    /** Read a range (e.g. "students!A:Z") returning rows as list of string lists. */
    fun readRange(range: String): List<List<String>> {
        val url = "${baseUrl()}/values/${URLEncoder.encode(range, "UTF-8")}?majorDimension=ROWS"
        val request = authorizedRequest(url).get().build()
        val body = execute(request)
        val values = JSONObject(body).optJSONArray("values") ?: return emptyList()
        val rows = mutableListOf<List<String>>()
        for (i in 0 until values.length()) {
            val rowArr = values.getJSONArray(i)
            val row = mutableListOf<String>()
            for (j in 0 until rowArr.length()) {
                row.add(rowArr.optString(j, ""))
            }
            rows.add(row)
        }
        return rows
    }

    /**
     * Overwrite a full range with [rows]. Clears the range first via a leading blank write
     * is avoided by using "update" with USER_ENTERED, which replaces the exact range.
     */
    fun writeRange(range: String, rows: List<List<String>>) {
        val encoded = URLEncoder.encode(range, "UTF-8")
        val url = "${baseUrl()}/values/${encoded}?valueInputOption=USER_ENTERED"
        val values = JSONArray()
        rows.forEach { row ->
            val arr = JSONArray()
            row.forEach { arr.put(it) }
            values.put(arr)
        }
        val payload = JSONObject()
            .put("range", range)
            .put("majorDimension", "ROWS")
            .put("values", values)
        val request = authorizedRequest(url)
            .put(payload.toString().toRequestBody(JSON))
            .build()
        execute(request)
    }

    private fun authorizedRequest(url: String): Request.Builder {
        val token = auth.getAccessToken()
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
    }

    private fun execute(request: Request): String {
        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                throw SheetsApiException(response.code, body)
            }
            return body
        }
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}

class SheetsApiException(val code: Int, val body: String) : Exception(messageFor(code, body)) {
    companion object {
        private fun messageFor(code: Int, body: String): String = when (code) {
            403 -> "Permission denied. In Google Sheets, open this spreadsheet and share it with the " +
                "service account email (File > Share) as an Editor, then retry."
            404 -> "Spreadsheet not found. Check the Spreadsheet ID is correct and not deleted."
            401 -> "Not authorized. Re-enter your service account JSON in Settings."
            else -> "Sheets API error $code: ${body.take(200)}"
        }
    }
}
