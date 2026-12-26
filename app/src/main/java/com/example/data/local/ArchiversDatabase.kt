package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StudentEntity::class,
        MembershipEntity::class,
        PaymentEntity::class,
        LibraryInfoEntity::class,
        PaymentAuditLogEntity::class,
        PaymentSecurityPinEntity::class,
        SeatBookingEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ArchiversDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        @Volatile
        private var INSTANCE: ArchiversDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE students ADD COLUMN shiftTime TEXT NOT NULL DEFAULT 'FULL_DAY'"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE library_info ADD COLUMN morningShiftPrice REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE library_info ADD COLUMN noonShiftPrice REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE library_info ADD COLUMN afternoonShiftPrice REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE library_info ADD COLUMN eveningShiftPrice REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE library_info ADD COLUMN fullDayShiftPrice REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE memberships ADD COLUMN discountAmount REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE payments ADD COLUMN studentName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payments ADD COLUMN registrationNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payments ADD COLUMN paymentCategory TEXT NOT NULL DEFAULT 'DUES_CLEARANCE'")
                db.execSQL(
                    """
                    UPDATE payments SET
                      studentName = COALESCE((SELECT fullName FROM students WHERE students.id = payments.studentId), ''),
                      registrationNumber = COALESCE((SELECT registrationNumber FROM students WHERE students.id = payments.studentId), '')
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Rebuild payments table with nullable studentId/membershipId (ON DELETE SET NULL)
                // and independent snapshot metadata so student deletions never erase payments.
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payments_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `studentId` INTEGER,
                        `membershipId` INTEGER,
                        `studentName` TEXT NOT NULL,
                        `registrationNumber` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `paymentMode` TEXT NOT NULL,
                        `paymentCategory` TEXT NOT NULL,
                        `paymentEpochDay` INTEGER NOT NULL,
                        `upiTransactionId` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `isDeletedStudent` INTEGER NOT NULL,
                        `deletedStudentAtMillis` INTEGER,
                        `seatNumberSnapshot` TEXT NOT NULL,
                        `membershipPeriodSnapshot` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`studentId`) REFERENCES `students`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`membershipId`) REFERENCES `memberships`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO `payments_new` (
                        `id`, `studentId`, `membershipId`, `studentName`, `registrationNumber`,
                        `amount`, `paymentMode`, `paymentCategory`, `paymentEpochDay`,
                        `upiTransactionId`, `note`, `isDeletedStudent`, `deletedStudentAtMillis`,
                        `seatNumberSnapshot`, `membershipPeriodSnapshot`, `createdAtMillis`, `updatedAtMillis`
                    )
                    SELECT
                        p.`id`,
                        p.`studentId`,
                        p.`membershipId`,
                        CASE WHEN p.`studentName` = '' THEN COALESCE(s.`fullName`, '') ELSE p.`studentName` END,
                        CASE WHEN p.`registrationNumber` = '' THEN COALESCE(s.`registrationNumber`, '') ELSE p.`registrationNumber` END,
                        p.`amount`,
                        p.`paymentMode`,
                        p.`paymentCategory`,
                        p.`paymentEpochDay`,
                        p.`upiTransactionId`,
                        p.`note`,
                        CASE WHEN s.`id` IS NULL THEN 1 ELSE 0 END,
                        NULL,
                        COALESCE(s.`seatNumber`, ''),
                        '',
                        p.`createdAtMillis`,
                        p.`createdAtMillis`
                    FROM `payments` p
                    LEFT JOIN `students` s ON s.`id` = p.`studentId`
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE `payments`")
                db.execSQL("ALTER TABLE `payments_new` RENAME TO `payments`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_studentId` ON `payments` (`studentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_membershipId` ON `payments` (`membershipId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_paymentEpochDay` ON `payments` (`paymentEpochDay`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payment_audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `paymentId` INTEGER,
                        `studentId` INTEGER,
                        `studentName` TEXT NOT NULL,
                        `registrationNumber` TEXT NOT NULL,
                        `originalAmount` REAL NOT NULL,
                        `updatedAmount` REAL,
                        `paymentMode` TEXT NOT NULL,
                        `paymentCategory` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `modificationDetails` TEXT NOT NULL,
                        `isDeletedStudent` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_audit_logs_paymentId` ON `payment_audit_logs` (`paymentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_audit_logs_timestampMillis` ON `payment_audit_logs` (`timestampMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_audit_logs_action` ON `payment_audit_logs` (`action`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payment_security_pin` (
                        `id` INTEGER NOT NULL,
                        `pinHashHex` TEXT NOT NULL,
                        `saltHex` TEXT NOT NULL,
                        `iterations` INTEGER NOT NULL,
                        `failedAttempts` INTEGER NOT NULL,
                        `lockedUntilMillis` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                installSecurityTriggers(db)
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `seat_bookings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `seatNumber` INTEGER NOT NULL,
                        `shiftTime` TEXT NOT NULL,
                        `studentId` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`studentId`) REFERENCES `students`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_seat_bookings_seatNumber_shiftTime` ON `seat_bookings` (`seatNumber`, `shiftTime`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_seat_bookings_studentId` ON `seat_bookings` (`studentId`)"
                )
            }
        }

        fun installSecurityTriggers(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `prevent_audit_log_update`
                BEFORE UPDATE ON `payment_audit_logs`
                BEGIN
                    SELECT RAISE(ABORT, 'Payment Activity Log records are immutable');
                END
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `prevent_audit_log_delete`
                BEFORE DELETE ON `payment_audit_logs`
                BEGIN
                    SELECT RAISE(ABORT, 'Payment Activity Log records cannot be deleted');
                END
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS `preserve_payments_on_student_delete`
                BEFORE DELETE ON `students`
                BEGIN
                    UPDATE `payments` SET
                        `studentName` = CASE WHEN `studentName` = '' THEN OLD.`fullName` ELSE `studentName` END,
                        `registrationNumber` = CASE WHEN `registrationNumber` = '' THEN OLD.`registrationNumber` ELSE `registrationNumber` END,
                        `seatNumberSnapshot` = CASE WHEN `seatNumberSnapshot` = '' THEN OLD.`seatNumber` ELSE `seatNumberSnapshot` END,
                        `isDeletedStudent` = 1,
                        `deletedStudentAtMillis` = COALESCE(`deletedStudentAtMillis`, CAST(strftime('%s','now') AS INTEGER) * 1000)
                    WHERE `studentId` = OLD.`id`;
                END
                """.trimIndent()
            )
        }

        val SECURITY_CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                installSecurityTriggers(db)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                installSecurityTriggers(db)
            }
        }

        fun getInstance(context: Context): ArchiversDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArchiversDatabase::class.java,
                    "archivers_library.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .addCallback(SECURITY_CALLBACK)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
