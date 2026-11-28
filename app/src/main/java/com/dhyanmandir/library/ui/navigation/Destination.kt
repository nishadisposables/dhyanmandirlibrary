package com.dhyanmandir.library.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** Bottom-bar tabs and other nav routes. */
sealed class Destination(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : Destination("dashboard", "Home", Icons.Filled.Home)
    data object Payment : Destination("payment", "Payment", Icons.Filled.AttachMoney)
    data object Dues : Destination("dues", "Dues", Icons.Filled.Notifications)
    data object Expense : Destination("expense", "Expense", Icons.Filled.ReceiptLong)
    data object Reports : Destination("reports", "Reports", Icons.Filled.BarChart)
    data object Settings : Destination("settings", "Settings", Icons.Filled.Settings)

    /** Student list - reached from the People action in the top bar. */
    data object Students : Destination("students", "Students", Icons.Filled.People)

    /** Profile editor - reached from the navigation drawer. */
    data object Profile : Destination("profile", "Profile Edit", Icons.Filled.Person)
}

val bottomDestinations = listOf(
    Destination.Dashboard,
    Destination.Payment,
    Destination.Dues,
    Destination.Expense,
    Destination.Reports
)
