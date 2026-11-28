package com.dhyanmandir.library.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dhyanmandir.library.DhyanMandirApp
import com.dhyanmandir.library.util.DateUtils
import kotlinx.coroutines.flow.first

/**
 * Runs each morning (scheduled to ~8:00 AM) and posts a notification summarising
 * students whose seat-fee "to date" has lapsed.
 */
class DueReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val locator = (applicationContext as DhyanMandirApp).serviceLocator
            val today = DateUtils.todayIso()
            val due = locator.repository.observeDueStudents(today).first()
            if (due.isNotEmpty()) {
                NotificationHelper.notifyDues(
                    applicationContext,
                    due.size,
                    due.map { it.student.name }
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
