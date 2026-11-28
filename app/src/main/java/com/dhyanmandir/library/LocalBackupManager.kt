package com.dhyanmandir.library

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class LocalBackupManager(private val context: Context) {

    private val TAG = "LocalBackupManager"

    private val prefs: SharedPreferences =
        context.getSharedPreferences("dhyan_mandir_preferences", Context.MODE_PRIVATE)
    private var lastBackupTimestamp: Long = 0

    private val dbFile: File
        get() = File(context.filesDir, "databases/dhyan_mandir_library.db")

    fun loadLastBackupTimestamp(): Long = prefs.getString("last_backup_timestamp", "0")?.toLong() ?: 0L

    fun saveLastBackupTimestamp(timestamp: Long) {
        prefs.edit().putLong("last_backup_timestamp", timestamp).apply()
        lastBackupTimestamp = timestamp
    }

    fun setLastBackupTimestamp(millis: Long) { saveLastBackupTimestamp(millis) }
    fun getLastBackupTimestamp(): Long = loadLastBackupTimestamp()

    suspend fun backupNow(onResult: (Boolean, String?) -> Unit) {
        val uri = withContext(Dispatchers.IO) { exportBackup() }
        if (uri != null) {
            setLastBackupTimestamp(System.currentTimeMillis())
            onResult(true, null)
        } else {
            onResult(false, "Backup failed")
        }
    }

    suspend fun exportBackup(): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                if (!dbFile.exists()) {
                    Log.w(TAG, "Database not found: ${dbFile.absolutePath}")
                    return@withContext null
                }
                val backupFileName = "dhyan_mandir_backup_${System.currentTimeMillis()}.db"
                val outputDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.cacheDir
                val backupFile = File(outputDir, backupFileName)
                copyFile(dbFile, backupFile)
                saveLastBackupTimestamp(System.currentTimeMillis())
                val authority = "${context.packageName}.fileprovider"
                FileProvider.getUriForFile(context, authority, backupFile)
            } catch (e: IOException) {
                Log.e(TAG, "Export failed", e)
                null
            }
        }
    }

    suspend fun importBackup(inputUri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(inputUri) ?: return@withContext false
                input.use { inStream -> 
                    val dbFile2 = dbFile
                    dbFile2.parentFile.mkdirs()
                    FileOutputStream(dbFile2).use { outStream -> 
                        copyStream(inStream, outStream)
                    }
                }
                saveLastBackupTimestamp(System.currentTimeMillis())
                true
            } catch (e: IOException) {
                Log.e(TAG, "Import failed", e)
                false
            }
        }
    }

    private fun copyFile(source: File, destination: File) {
        FileInputStream(source).use { inStream -> 
            FileOutputStream(destination).use { outStream -> 
                copyStream(inStream, outStream)
            }
        }
    }

    private fun copyStream(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(8192)
        var read: Int
        read = input.read(buffer)
        while (read != -1) {
            output.write(buffer, 0, read)
            read = input.read(buffer)
        }
        output.flush()
    }

    fun hasBackupFile(): Boolean {
        val outputDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        return outputDir?.listFiles()?.any { it.extension == "db" } == true
    }
}