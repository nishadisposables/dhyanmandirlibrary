package com.dhyanmandir.library.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dhyanmandir.library.LocalBackupManager

/**
 * Periodic auto-backup. Runs silently; no sign-in required.
 */
class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val localBackupManager = LocalBackupManager(applicationContext)

    override suspend fun doWork(): Result {
        return try {
            localBackupManager.backupNow { success, message ->
                if (!success) {
                    // ignore for auto-sync
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
