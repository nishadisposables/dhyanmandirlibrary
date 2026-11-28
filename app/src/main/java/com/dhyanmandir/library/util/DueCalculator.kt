package com.dhyanmandir.library.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Per-student fee position, derived from the student's own monthly fee and the
 * window their payments cover.
 *
 * The window runs from the earliest `from_date` to the latest `to_date` of the
 * student's payments. [monthsCovered] is how many months of seat that window buys,
 * so a 3-month prepayment correctly costs three months of fee. [totalPaid] is the
 * sum of every amount the student has paid.
 *
 * [shortfall] is the money still owed on that window. It is informational only —
 * the app's due/overdue status stays driven by dates.
 */
data class FeeStatus(
    val monthlyFee: Double,
    val totalPaid: Double,
    val monthsCovered: Int,
    val dueAmount: Double,
    val shortfall: Double,
    val isPartPaid: Boolean
)

object DueCalculator {

    /** The standardised one-month fee used when a student's own value is missing/invalid. */
    const val DEFAULT_MONTHLY_FEE = 300.0

    /**
     * Months of seat bought by the payment window [fromDate]..[toDate].
     * `to_date` is the "paid up to" boundary, so it is exclusive: 01-01→01-02 is one month.
     * A partial month still counts as a month, because the fee is charged monthly.
     */
    fun monthsCovered(fromDate: String?, toDate: String?): Int {
        val start = parse(fromDate) ?: return 0
        val end = parse(toDate) ?: return 0
        if (start > end) return 0
        return maxOf(1, ChronoUnit.MONTHS.between(start, end).toInt())
    }

    /**
     * Fee position for one student.
     *
     * A student who has never paid is owed one month's fee ([dueAmount]) but is not
     * "part paid" — they are simply due, which the date rule already reports.
     */
    fun calculate(
        monthlyFee: Double,
        totalPaid: Double,
        fromDate: String? = null,
        toDate: String? = null
    ): FeeStatus {
        val effectiveFee =
            if (!monthlyFee.isFinite() || monthlyFee <= 0.0) DEFAULT_MONTHLY_FEE else monthlyFee
        val paid = totalPaid.coerceAtLeast(0.0)
        val months = monthsCovered(fromDate, toDate)
        val chargeableMonths = maxOf(months, 1)
        val due = effectiveFee * chargeableMonths
        val shortfall = maxOf(0.0, due - paid)
        return FeeStatus(
            monthlyFee = effectiveFee,
            totalPaid = paid,
            monthsCovered = months,
            dueAmount = due,
            shortfall = shortfall,
            isPartPaid = paid > 0.0 && shortfall > 0.0
        )
    }

    private fun parse(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        return runCatching { LocalDate.parse(value.take(10)) }.getOrNull()
    }
}