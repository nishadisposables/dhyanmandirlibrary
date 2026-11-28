package com.dhyanmandir.library.data.local

import androidx.room.TypeConverter
import com.dhyanmandir.library.data.local.entity.PaymentMode
import com.dhyanmandir.library.data.local.entity.ReminderStatus

/** Room converters for enum columns, stored as their plain name strings. */
class Converters {
    @TypeConverter
    fun fromPaymentMode(mode: PaymentMode): String = mode.name

    @TypeConverter
    fun toPaymentMode(value: String): PaymentMode =
        PaymentMode.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
            ?: PaymentMode.Cash

    @TypeConverter
    fun fromReminderStatus(status: ReminderStatus): String = status.name

    @TypeConverter
    fun toReminderStatus(value: String): ReminderStatus =
        ReminderStatus.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
            ?: ReminderStatus.Pending
}
