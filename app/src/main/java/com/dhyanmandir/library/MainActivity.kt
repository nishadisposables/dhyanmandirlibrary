package com.dhyanmandir.library

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.dhyanmandir.library.ui.dashboard.DashboardViewModel
import com.dhyanmandir.library.ui.dashboard.DashboardScreen
import com.dhyanmandir.library.ui.dashboard.PeriodMode
import com.dhyanmandir.library.ui.drawer.AppDrawer
import com.dhyanmandir.library.ui.dues.DuesScreen
import com.dhyanmandir.library.ui.dues.DuesViewModel
import com.dhyanmandir.library.ui.expense.ExpenseScreen
import com.dhyanmandir.library.ui.expense.ExpenseViewModel
import com.dhyanmandir.library.ui.navigation.Destination
import com.dhyanmandir.library.ui.navigation.bottomDestinations
import com.dhyanmandir.library.ui.payment.PaymentScreen
import com.dhyanmandir.library.ui.payment.PaymentViewModel
import com.dhyanmandir.library.ui.profile.ProfileEditScreen
import com.dhyanmandir.library.ui.profile.ProfileViewModel
import com.dhyanmandir.library.ui.reports.ReportsScreen
import com.dhyanmandir.library.ui.reports.ReportsViewModel
import com.dhyanmandir.library.util.PdfReportGenerator
import com.dhyanmandir.library.ui.settings.SettingsScreen
import com.dhyanmandir.library.ui.settings.SettingsViewModel
import com.dhyanmandir.library.ui.students.StudentsScreen
import com.dhyanmandir.library.ui.students.StudentsViewModel

class MainActivity : ComponentActivity() {

    private val dashboardViewModel: DashboardViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val paymentViewModel: PaymentViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val duesViewModel: DuesViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val expenseViewModel: ExpenseViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val reportsViewModel: ReportsViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val settingsViewModel: SettingsViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val studentsViewModel: StudentsViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }
    private val profileViewModel: ProfileViewModel by viewModels {
        AppViewModelFactory((application as DhyanMandirApp).serviceLocator)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScaffold(
                        dashboardViewModel = dashboardViewModel,
                        paymentViewModel = paymentViewModel,
                        duesViewModel = duesViewModel,
                        expenseViewModel = expenseViewModel,
                        reportsViewModel = reportsViewModel,
                        settingsViewModel = settingsViewModel,
                        studentsViewModel = studentsViewModel,
                        profileViewModel = profileViewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    dashboardViewModel: DashboardViewModel,
    paymentViewModel: PaymentViewModel,
    duesViewModel: DuesViewModel,
    expenseViewModel: ExpenseViewModel,
    reportsViewModel: ReportsViewModel,
    settingsViewModel: SettingsViewModel,
    studentsViewModel: StudentsViewModel,
    profileViewModel: ProfileViewModel
) {
    val context = LocalContext.current
    val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val paymentState by paymentViewModel.uiState.collectAsStateWithLifecycle()
    val duesState by duesViewModel.uiState.collectAsStateWithLifecycle()
    val expenseState by expenseViewModel.uiState.collectAsStateWithLifecycle()
    val reportsState by reportsViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val studentsState by studentsViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()

    // File picker launcher for import backup
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent("*/*")
    ) { uri: Uri? ->
        uri?.let { settingsViewModel.importBackup(it) }
    }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val reportScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = { 
            AppDrawer(
                onNavigateToSettings = {
                    navController.navigate(Destination.Settings.route)
                    drawerScope.launch { drawerState.close() }
                },
                onNavigateToProfile = {
                    navController.navigate(Destination.Profile.route)
                    drawerScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Dhyan Mandir Library", fontSize = 20.sp) },
                    navigationIcon = {
                        IconButton(
                            onClick = { 
                                drawerScope.launch { drawerState.open() }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open drawer"
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(Destination.Students.route) }) {
                            Icon(Icons.Filled.People, contentDescription = "Students")
                        }
                    }
                )
            },
            bottomBar = {
                BottomNavigationBar(
                    navController = navController,
                    drawerScope = drawerScope,
                    drawerState = drawerState
                )
            }
        ) { innerPadding ->
            NavHost(navController, Destination.Dashboard.route, Modifier.padding(innerPadding)) {
                composable(Destination.Dashboard.route) {
                    DashboardScreen(
                        state = dashboardState,
                        onPeriodMode = { mode: PeriodMode -> dashboardViewModel.setPeriodMode(mode) },
                        onSetMonth = { month: String -> dashboardViewModel.setMonth(month) },
                        onSetYear = { year: String -> dashboardViewModel.setYear(year) },
                        onLogPayment = { _: Long? -> },
                        onPostpone = { studentId: Long, date: String, reason: String? ->
                            dashboardViewModel.postpone(studentId = studentId, newDate = date, remarks = reason ?: "") { _ -> }
                        },
                        onShift = { studentId: Long, name: String, seat: Int ->
                            dashboardViewModel.shiftSeat(studentId = studentId, name = name, seatNumber = seat) { _ -> }
                        },
                        onEditStudent = { result: com.dhyanmandir.library.ui.students.StudentEditResult ->
                            dashboardViewModel.updateStudent(result = result) { _ -> }
                        },
                        onSync = { dashboardViewModel.syncNow { _, _ -> } },
                        onDarkModeToggle = { dashboardViewModel.setDarkTheme(!dashboardState.isDarkTheme) }
                    )
                }
                composable(Destination.Payment.route) {
                    PaymentScreen(
                        state = paymentState,
                        onSearch = paymentViewModel::onSearchChange,
                        onSelectStudent = paymentViewModel::selectStudent,
                        onEnableNew = { paymentViewModel.enableNewStudent(it) },
                        onAmount = { paymentViewModel.onAmount(it) },
                        onMode = { paymentViewModel.onMode(it) },
                        onFromDate = { paymentViewModel.onFromDate(it) },
                        onToDate = { paymentViewModel.onToDate(it) },
                        onRemarks = { paymentViewModel.onRemarks(it) },
                        onNewName = { paymentViewModel.onNewName(it) },
                        onNewPhone = { paymentViewModel.onNewPhone(it) },
                        onNewSeat = { paymentViewModel.onNewSeat(it) },
                        onSave = paymentViewModel::save,
                        onClearMessage = paymentViewModel::clearMessage,
                        recentPayments = paymentViewModel.recentPayments.value,
                        onEditPayment = { payment, studentName -> paymentViewModel.openEditPayment(payment, studentName) },
                        onEditAmount = { paymentViewModel.onEditAmount(it) },
                        onEditMode = { paymentViewModel.onEditMode(it) },
                        onEditFromDate = { paymentViewModel.onEditFromDate(it) },
                        onEditToDate = { paymentViewModel.onEditToDate(it) },
                        onEditRemarks = { paymentViewModel.onEditRemarks(it) },
                        onSaveEdit = paymentViewModel::saveEdit,
                        onDeletePayment = { id, onResult -> paymentViewModel.deletePayment(id, onResult) },
                        onCancelEdit = paymentViewModel::cancelEdit,
                        snackbar = remember { androidx.compose.material3.SnackbarHostState() }
                    )
                }
                composable(Destination.Dues.route) {
                    DuesScreen(
                        state = duesState,
                        dueStudents = duesViewModel.dueStudents.value,
                        profile = duesViewModel.profile.value,
                        onMarkPaid = { row -> duesViewModel.markPaid(row) },
                        onOpenPostpone = { row -> duesViewModel.openPostpone(row) },
                        onPostponeDate = { duesViewModel.onPostponeDate(it) },
                        onPostponeRemarks = { duesViewModel.onPostponeRemarks(it) },
                        onConfirmPostpone = { duesViewModel.confirmPostpone() },
                        onDismissPostpone = { duesViewModel.dismissPostpone() },
                        onOpenReply = { row -> duesViewModel.openReply(row) },
                        onSaveReply = { duesViewModel.saveReply() },
                        onReplyDraft = { duesViewModel.onReplyDraft(it) },
                        onDismissReply = { duesViewModel.dismissReply() },
                        onSendQr = { row, amount -> duesViewModel.sendQr(context, row, amount) },
                        onClearMessage = { duesViewModel.clearMessage() },
                        onOpenDuesEdit = { row -> duesViewModel.openDuesEdit(row) },
                        onDuesEditAmount = { duesViewModel.onDuesEditAmount(it) },
                        onDuesEditMode = { duesViewModel.onDuesEditMode(it) },
                        onDuesEditFromDate = { duesViewModel.onDuesEditFromDate(it) },
                        onDuesEditToDate = { duesViewModel.onDuesEditToDate(it) },
                        onDuesEditFromTime = { duesViewModel.onDuesEditFromTime(it) },
                        onDuesEditToTime = { duesViewModel.onDuesEditToTime(it) },
                        onDuesEditRemarks = { duesViewModel.onDuesEditRemarks(it) },
                        onSaveDuesEdit = { duesViewModel.saveDuesEdit() },
                        onDismissDuesEdit = { duesViewModel.dismissDuesEdit() },
                        onOpenPaidUpTo = { row -> duesViewModel.openPaidUpTo(row) },
                        onPaidUpTo = { duesViewModel.onPaidUpTo(it) },
                        onSavePaidUpTo = { duesViewModel.savePaidUpTo() },
                        onDismissPaidUpTo = { duesViewModel.dismissPaidUpTo() },
                        snackbar = remember { androidx.compose.material3.SnackbarHostState() }
                    )
                }
                composable(Destination.Expense.route) {
                    ExpenseScreen(
                        state = expenseState,
                        onTitle = expenseViewModel::onTitle,
                        onAmount = expenseViewModel::onAmount,
                        onMode = expenseViewModel::onMode,
                        onDate = expenseViewModel::onDate,
                        onRemarks = expenseViewModel::onRemarks,
                        onSave = expenseViewModel::save,
                        onClearMessage = expenseViewModel::clearMessage,
                        recentExpenses = expenseViewModel.recentExpenses.value,
                        onEditExpense = expenseViewModel::openEdit,
                        onEditTitle = expenseViewModel::onEditTitle,
                        onEditAmount = expenseViewModel::onEditAmount,
                        onEditMode = expenseViewModel::onEditMode,
                        onEditDate = expenseViewModel::onEditDate,
                        onEditRemarks = expenseViewModel::onEditRemarks,
                        onSaveEdit = expenseViewModel::saveEdit,
                        onCancelEdit = expenseViewModel::cancelEdit,
                        snackbar = remember { androidx.compose.material3.SnackbarHostState() }
                    )
                }
                composable(Destination.Reports.route) {
                    ReportsScreen(
                        state = reportsState,
                        onSetTab = reportsViewModel::setTab,
                        onLedgerFromDate = reportsViewModel::setLedgerFromDate,
                        onLedgerToDate = reportsViewModel::setLedgerToDate,
                        onLedgerSearch = reportsViewModel::setLedgerSearch,
                        onLedgerMode = reportsViewModel::setLedgerMode,
                        onTypeFilter = reportsViewModel::setTypeFilter,
                        onClearLedgerFilters = reportsViewModel::clearLedgerFilters,
                        onSeatByMonth = reportsViewModel::setSeatByMonth,
                        onSeatMonth = reportsViewModel::setSeatMonth,
                        onSeatYear = reportsViewModel::setSeatYear,
                        onSeatSearch = reportsViewModel::setSeatSearch,
                        onSeatExportPdf = {
            reportScope.launch {
                try {
                    val file = PdfReportGenerator.generateSeatReport(
                        context,
                        periodLabel = "${reportsState.seatMonth} / ${reportsState.seatYear}",
                        rows = reportsState.seatResults,
                        total = reportsState.seatTotal,
                        cash = reportsState.seatCash,
                        online = reportsState.seatOnline
                    )
                    PdfReportGenerator.share(context, file)
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Export failed: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        },
                        onClearSeatFilters = reportsViewModel::clearSeatFilters,
                        snackbar = remember { androidx.compose.material3.SnackbarHostState() }
                    )
                }
                composable(Destination.Settings.route) {
                    SettingsScreen(
                        state = settingsState,
                        onBack = { navController.popBackStack() },
                        onAddRow = { settingsViewModel.addRow() },
                        onRemoveRow = { index -> settingsViewModel.removeRow(index) },
                        onRowField = { index, transform -> settingsViewModel.updateRow(index, transform) },
                        onSaveSeatLayout = { settingsViewModel.saveSeatLayout() },
                        onClearMessage = { settingsViewModel.clearMessage() },
                        onExportBackup = { settingsViewModel.exportBackup() },
                        onImportBackup = { importBackupLauncher.launch("*/*") },
                        snackbar = remember { androidx.compose.material3.SnackbarHostState() },
                        settingsViewModel = settingsViewModel
                    )
                }
                composable(Destination.Profile.route) {
                    ProfileEditScreen(
                        state = profileState,
                        onBack = { navController.popBackStack() },
                        onName = profileViewModel::onName,
                        onAddress = profileViewModel::onAddress,
                        onPhone = profileViewModel::onPhone,
                        onUpi = profileViewModel::onUpi,
                        onTemplate = profileViewModel::onTemplate,
                        onSave = profileViewModel::saveProfile,
                        onClearMessage = profileViewModel::clearMessage,
                        snackbar = remember { androidx.compose.material3.SnackbarHostState() }
                    )
                }
                composable(Destination.Students.route) {
                    StudentsScreen(
                        state = studentsState,
                        onQuery = studentsViewModel::setQuery,
                        onEditStudent = { result -> studentsViewModel.updateStudent(result) { _ -> } },
                        onDeleteStudent = { student -> studentsViewModel.deleteStudent(student) { _ -> } },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomNavigationBar(
    navController: androidx.navigation.NavController,
    drawerScope: kotlinx.coroutines.CoroutineScope,
    drawerState: androidx.compose.material3.DrawerState
) {
    val items = bottomDestinations
    NavigationBar(modifier = Modifier.fillMaxWidth()) {
        items.forEach { dest ->
            val selected = navController.currentDestination?.route == dest.route
            NavigationBarItem(
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(dest.label) },
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(dest.route)
                    }
                }
            )
        }
    }
}