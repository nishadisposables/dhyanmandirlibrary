package com.dhyanmandir.library.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dhyanmandir.library.data.local.dao.ExpenseDao
import com.dhyanmandir.library.data.local.dao.LibraryProfileDao
import com.dhyanmandir.library.data.local.dao.PaymentDao
import com.dhyanmandir.library.data.local.dao.ReminderDao
import com.dhyanmandir.library.data.local.dao.SeatDao
import com.dhyanmandir.library.data.local.dao.SeatRowDao
import com.dhyanmandir.library.data.local.dao.StudentDao
import com.dhyanmandir.library.data.local.entity.Expense
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.local.entity.LibrarySettings
import com.dhyanmandir.library.data.local.entity.Payment
import com.dhyanmandir.library.data.local.entity.Reminder
import com.dhyanmandir.library.data.local.entity.SeatRow
import com.dhyanmandir.library.data.local.entity.Student

@Database(
    entities = [
        Student::class,
        Payment::class,
        Reminder::class,
        Expense::class,
        LibraryProfile::class,
        LibrarySettings::class,
        SeatRow::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun paymentDao(): PaymentDao
    abstract fun reminderDao(): ReminderDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun libraryProfileDao(): LibraryProfileDao
    abstract fun seatRowDao(): SeatRowDao
    abstract fun seatDao(): SeatDao

    companion object {
        /**
         * v1 -> v2: adds the library_profile and seat_rows tables used by the seat grid
         * and master settings. Non-destructive: existing data is preserved.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `library_profile` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`address` TEXT NOT NULL, " +
                        "`phone` TEXT NOT NULL, " +
                        "`upiId` TEXT NOT NULL, " +
                        "`whatsappDuesTemplate` TEXT NOT NULL, " +
                        "`email` TEXT NOT NULL DEFAULT '', " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `seat_rows` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`rowIndex` INTEGER NOT NULL, " +
                        "`rowLabel` TEXT, " +
                        "`seatCount` INTEGER NOT NULL, " +
                        "`startNumber` INTEGER NOT NULL, " +
                        "`endNumber` INTEGER NOT NULL)"
                )
            }
        }

        /**
         * v2 -> v3: adds reminders and expenses tables.
         * Non-destructive: existing data is preserved with safe defaults.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`student_id` INTEGER NOT NULL, " +
                        "`due_date` TEXT NOT NULL, " +
                        "`remind_on` TEXT NOT NULL, " +
                        "`sent` INTEGER NOT NULL DEFAULT 0, " +
                        "`created_at` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `expenses` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`payment_mode` TEXT NOT NULL, " +
                        "`expense_date` TEXT NOT NULL, " +
                        "`remarks` TEXT)"
                )
            }
        }

        /**
         * v3 -> v4: adds `from_time` and `to_time` to payments for finer-grained time-range tracking.
         * Non-destructive: existing data is preserved with safe defaults.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `payments` ADD COLUMN `from_time` TEXT NOT NULL DEFAULT '00:00'"
                )
                db.execSQL(
                    "ALTER TABLE `payments` ADD COLUMN `to_time` TEXT NOT NULL DEFAULT '23:59'"
                )
            }
        }

        /**
         * v4 -> v5: adds email column to library_profile for multi-user email support.
         * Non-destructive: existing data is preserved with safe defaults.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `library_profile` ADD COLUMN `email` TEXT NOT NULL DEFAULT ''"
                )
            }
        }
    }
}