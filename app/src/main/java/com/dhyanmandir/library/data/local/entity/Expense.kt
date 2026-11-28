package com.dhyanmandir.library.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * An operational expense (e.g. Electricity, Rent, Stationery).
 * [expenseDate] is an ISO yyyy-MM-dd string.
 */
@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    @ColumnInfo(name = "payment_mode") val paymentMode: PaymentMode,
    @ColumnInfo(name = "expense_date") val expenseDate: String,
    val remarks: String? = null
)
