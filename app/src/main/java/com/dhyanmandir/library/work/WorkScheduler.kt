package com.dhyanmandir.library.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.dhyanmandir.library.sync.SyncWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Registers the periodic background jobs:
 *  - [DueReminderWorker] at ~8:00 AM daily.
 *  - [SyncWorker] periodically to auto-backup to Google Sheets.
 *
 * WorkManager's periodic scheduling is inexact on modern Android (subject to Doze),
 * which satisfies the "daily alarm" requirement without exact-alarm permissions.
 */
object WorkScheduler {

    private const val DUES_WORK = "daily_dues_reminder_work"
    private const val SYNC_WORK = "periodic_sheets_sync_work"

    fun scheduleDailyDuesReminder(context: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<DueReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(millisUntilNext8am(), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                DUES_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }.onFailure { error ->
            // WorkManager may not be initialised yet (or may fail on strict OEMs).
            // A missing reminder must never prevent the app from starting.
            android.util.Log.w("WorkScheduler", "Could not schedule dues reminder", error)
        }
    }

    fun schedulePeriodicSync(context: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                SYNC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }.onFailure { error ->
            android.util.Log.w("WorkScheduler", "Could not schedule periodic sync", error)
        }
    }

    /** Milliseconds from now until the next 8:00 AM local time (at least 1 minute). */
    fun millisUntilNext8am(now: Calendar = Calendar.getInstance()): Long {
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }
}
