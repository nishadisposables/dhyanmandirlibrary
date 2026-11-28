package com.dhyanmandir.library.util

import java.util.Locale

/** Money formatting shared by the screens. */
object Money {

    /**
     * Format an amount as rupees, e.g. `₹ 300`, `₹ 1,250.50`.
     * Whole amounts drop the decimals; fractions keep them.
     */
    fun format(amount: Double): String {
        val safe = if (!amount.isFinite()) 0.0 else amount
        return if (safe == safe.toLong().toDouble()) {
            "₹ " + String.format(Locale.US, "%,d", safe.toLong())
        } else {
            "₹ " + String.format(Locale.US, "%,.2f", safe)
        }
    }
}