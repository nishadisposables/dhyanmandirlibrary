package com.dhyanmandir.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.dhyanmandir.library.LocalBackupManager
import com.dhyanmandir.library.sync.SheetsSyncManager
import com.dhyanmandir.library.ui.dashboard.DashboardViewModel
import com.dhyanmandir.library.ui.drawer.DrawerViewModel
import com.dhyanmandir.library.ui.dues.DuesViewModel
import com.dhyanmandir.library.ui.expense.ExpenseViewModel
import com.dhyanmandir.library.ui.payment.PaymentViewModel
import com.dhyanmandir.library.ui.profile.ProfileViewModel
import com.dhyanmandir.library.ui.reports.ReportsViewModel
import com.dhyanmandir.library.ui.settings.SettingsViewModel
import com.dhyanmandir.library.ui.students.StudentsViewModel

/**
 * Builds ViewModels from the [ServiceLocator] singletons without a DI framework.
 * Each ViewModel takes the repository and (where relevant) the sync manager + store.
 *
 * @param locator The ServiceLocator providing data access singletons.
 */
class AppViewModelFactory(
    private val locator: ServiceLocator
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val repo = locator.repository
        // Reuse the shared local backup manager from the locator instead of
        // constructing a fresh instance per ViewModel.
        val driveManager = locator.localBackupManager
        val sheetsSyncManager = locator.syncManager
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(repo, driveManager, sheetsSyncManager) as T

            modelClass.isAssignableFrom(PaymentViewModel::class.java) ->
                PaymentViewModel(repo, driveManager, sheetsSyncManager) as T

            modelClass.isAssignableFrom(ExpenseViewModel::class.java) ->
                ExpenseViewModel(repo, driveManager, sheetsSyncManager) as T

            modelClass.isAssignableFrom(DuesViewModel::class.java) ->
                DuesViewModel(repo, driveManager, sheetsSyncManager) as T

            modelClass.isAssignableFrom(ReportsViewModel::class.java) ->
                ReportsViewModel(repo) as T

            modelClass.isAssignableFrom(StudentsViewModel::class.java) ->
                StudentsViewModel(repo, sheetsSyncManager) as T

            modelClass.isAssignableFrom(DrawerViewModel::class.java) ->
                DrawerViewModel(repo, driveManager) as T

            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(repo, driveManager, sheetsSyncManager) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(repo, localBackupManager = locator.localBackupManager, sheetsSyncManager = locator.syncManager) as T

            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
