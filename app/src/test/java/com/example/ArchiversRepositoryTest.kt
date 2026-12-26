package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ArchiversDatabase
import com.example.data.local.LibraryInfoEntity
import com.example.data.local.MembershipEntity
import com.example.data.model.MembershipStatus
import com.example.data.model.PaymentAuditAction
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.SeatBookingResult
import com.example.data.model.SeatDotColor
import com.example.data.model.SeatUtils
import com.example.data.model.ShiftTime
import com.example.data.repository.DeleteStudentResult
import com.example.data.repository.LibraryRepository
import com.example.data.repository.PaymentMutationResult
import com.example.data.repository.PinOperationResult
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchiversRepositoryTest {

    private lateinit var db: ArchiversDatabase
    private lateinit var repository: LibraryRepository
    private val fixedToday = DateUtils.toEpochDay(2026, 11, 17)
    private var fakeNowMillis = 1_763_370_000_000L

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        fakeNowMillis = 1_763_370_000_000L
        db = Room.inMemoryDatabaseBuilder(context, ArchiversDatabase::class.java)
            .addCallback(ArchiversDatabase.SECURITY_CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = LibraryRepository(
            dao = db.libraryDao(),
            todayProvider = { fixedToday },
            nowMillisProvider = { fakeNowMillis },
            pinIterations = 2_000
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `database starts empty with zero fake demo data`() = runBlocking {
        val stats = repository.dashboardStats.first()
        val students = repository.studentSummaries.first()
        assertEquals(0, stats.totalStudents)
        assertEquals(0.0, stats.todaysCollection, 0.01)
        assertTrue(students.isEmpty())
    }

    @Test
    fun `shift wise pricing rules full day exclusivity durations and non-retroactive updates`() = runBlocking {
        // 1. Save all five shift prices
        val info = LibraryInfoEntity(
            id = 1,
            libraryName = "The Archivers Library",
            ownerName = "Rajesh Verma",
            morningShiftPrice = 800.0,
            noonShiftPrice = 600.0,
            afternoonShiftPrice = 650.0,
            eveningShiftPrice = 700.0,
            fullDayShiftPrice = 1800.0
        )
        repository.saveLibraryInfo(info)
        val savedInfo = repository.libraryInfo.first()
        assertEquals(800.0, savedInfo.morningShiftPrice, 0.01)
        assertEquals(600.0, savedInfo.noonShiftPrice, 0.01)
        assertEquals(650.0, savedInfo.afternoonShiftPrice, 0.01)
        assertEquals(700.0, savedInfo.eveningShiftPrice, 0.01)
        assertEquals(1800.0, savedInfo.fullDayShiftPrice, 0.01)

        // 2. Single shift & duration calculations (Morning = ₹800/mo; Three Months = Buy 2 get 1 free = ₹1,600)
        assertEquals(800.0, savedInfo.calculatePlanFee(listOf(ShiftTime.MORNING), 1), 0.01)
        assertEquals(1600.0, savedInfo.calculatePlanFee(listOf(ShiftTime.MORNING), 3), 0.01)
        assertEquals(9600.0, savedInfo.calculatePlanFee(listOf(ShiftTime.MORNING), 12), 0.01)

        // 3. Multiple shifts combine prices (Morning + Evening = 800 + 700 = 1500; 3 months = ₹3,000)
        val multiShifts = ShiftTime.toggleSelection(listOf(ShiftTime.MORNING), ShiftTime.EVENING)
        assertEquals(listOf(ShiftTime.MORNING, ShiftTime.EVENING), multiShifts)
        assertEquals(1500.0, savedInfo.calculatePlanFee(multiShifts, 1), 0.01)
        assertEquals(3000.0, savedInfo.calculatePlanFee(multiShifts, 3), 0.01)
        assertEquals(18000.0, savedInfo.calculatePlanFee(multiShifts, 12), 0.01)

        // 4. Full Day is separate and never combined with other shifts (3 months = 1800 * 2 = 3600)
        val fullDayAfterMulti = ShiftTime.toggleSelection(multiShifts, ShiftTime.FULL_DAY)
        assertEquals(listOf(ShiftTime.FULL_DAY), fullDayAfterMulti)
        assertEquals(1800.0, savedInfo.calculateMonthlyShiftPrice(fullDayAfterMulti), 0.01)
        assertEquals(3600.0, savedInfo.calculatePlanFee(fullDayAfterMulti, 3), 0.01)

        val noonAfterFullDay = ShiftTime.toggleSelection(fullDayAfterMulti, ShiftTime.NOON)
        assertEquals(listOf(ShiftTime.NOON), noonAfterFullDay)
        assertEquals(600.0, savedInfo.calculateMonthlyShiftPrice(noonAfterFullDay), 0.01)

        // Even if someone passes FULL_DAY alongside another shift directly, Full Day wins alone
        assertEquals(
            1800.0,
            savedInfo.calculateMonthlyShiftPrice(listOf(ShiftTime.MORNING, ShiftTime.FULL_DAY)),
            0.01
        )

        // 5. Custom duration calculation (exact 2 months, exact 3 months offer, & 15 days pro-rata)
        val twoMonthsEnd = DateUtils.addMonths(fixedToday, 2)
        val threeMonthsEnd = DateUtils.addMonths(fixedToday, 3)
        assertEquals(1600.0, savedInfo.calculateCustomFee(listOf(ShiftTime.MORNING), fixedToday, twoMonthsEnd), 0.01)
        assertEquals(1600.0, savedInfo.calculateCustomFee(listOf(ShiftTime.MORNING), fixedToday, threeMonthsEnd), 0.01)
        assertEquals(400.0, savedInfo.calculateCustomFee(listOf(ShiftTime.MORNING), fixedToday, fixedToday + 15L), 0.01)

        // 6. Enroll a student using Morning + Evening fee, then change shift prices in Settings
        val studentId = repository.addStudent(
            fullName = "Rohan Gupta",
            mobileNumber = "9811112233",
            registrationNumber = "AL-301",
            seatNumber = "B-09",
            shiftTimes = multiShifts,
            notes = "",
            assignMembership = true,
            planLabel = "Monthly",
            startEpochDay = fixedToday,
            expiryEpochDay = DateUtils.addMonths(fixedToday, 1),
            totalFee = savedInfo.calculatePlanFee(multiShifts, 1),
            initialPaidAmount = 1000.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            paymentNote = "Advance"
        )

        // Update Settings prices afterward
        repository.saveLibraryInfo(
            savedInfo.copy(
                morningShiftPrice = 1200.0,
                eveningShiftPrice = 1100.0
            )
        )

        // Existing student fee & payments must stay unchanged at 1500 fee / 1000 paid / 500 due
        val existingDetail = repository.observeStudentDetail(studentId).first()!!
        assertEquals(1500.0, existingDetail.totalFee, 0.01)
        assertEquals(1000.0, existingDetail.totalPaid, 0.01)
        assertEquals(500.0, existingDetail.totalDue, 0.01)
        assertEquals("Morning + Evening", existingDetail.student.shiftDisplayLabel)

        // 7. Discount calculation & persistence (Total 1500 - Discount 300 = Final Payable 1200)
        val discountedPayable = MembershipEntity.calculateFinalPayableAmount(1500.0, 300.0)
        assertEquals(1200.0, discountedPayable, 0.01)
        val discountedId = repository.addStudent(
            fullName = "Meera Joshi",
            mobileNumber = "9822223344",
            registrationNumber = "AL-302",
            seatNumber = "B-10",
            shiftTimes = multiShifts,
            notes = "",
            assignMembership = true,
            planLabel = "Monthly",
            startEpochDay = fixedToday,
            expiryEpochDay = DateUtils.addMonths(fixedToday, 1),
            totalFee = discountedPayable,
            discountAmount = 300.0,
            initialPaidAmount = 700.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            paymentNote = "Discount applied"
        )
        val discountedDetail = repository.observeStudentDetail(discountedId).first()!!
        val discountedMembership = discountedDetail.currentMembership!!.membership
        assertEquals(1500.0, discountedMembership.originalTotalFee, 0.01)
        assertEquals(300.0, discountedMembership.discountAmount, 0.01)
        assertEquals(1200.0, discountedMembership.finalPayableFee, 0.01)
        assertEquals(700.0, discountedDetail.totalPaid, 0.01)
        assertEquals(500.0, discountedDetail.totalDue, 0.01)
    }

    @Test
    fun `file backed database reopening preserves saved shift prices and migration 2 to 3 preserves records`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "test_migration_v2_to_v3.db")
        if (dbFile.exists()) dbFile.delete()

        // Create a v2 database manually with legacy rows
        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `students` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `mobileNumber` TEXT NOT NULL,
                        `registrationNumber` TEXT NOT NULL,
                        `seatNumber` TEXT NOT NULL,
                        `shiftTime` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `memberships` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `studentId` INTEGER NOT NULL,
                        `planLabel` TEXT NOT NULL,
                        `startEpochDay` INTEGER NOT NULL,
                        `expiryEpochDay` INTEGER NOT NULL,
                        `totalFee` REAL NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`studentId`) REFERENCES `students`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_memberships_studentId` ON `memberships` (`studentId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `studentId` INTEGER NOT NULL,
                        `membershipId` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `paymentMode` TEXT NOT NULL,
                        `paymentEpochDay` INTEGER NOT NULL,
                        `upiTransactionId` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`studentId`) REFERENCES `students`(`id`) ON DELETE RESTRICT,
                        FOREIGN KEY(`membershipId`) REFERENCES `memberships`(`id`) ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_studentId` ON `payments` (`studentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_membershipId` ON `payments` (`membershipId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_paymentEpochDay` ON `payments` (`paymentEpochDay`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `library_info` (
                        `id` INTEGER NOT NULL,
                        `libraryName` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `totalSeats` INTEGER NOT NULL,
                        `defaultMonthlyFee` REAL NOT NULL,
                        `upiId` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    "INSERT INTO students VALUES (1, 'Legacy Member', '9876500001', 'AL-01', 'S-1', 'MORNING', 'Existing', 0, 1000, 1000)"
                )
                db.execSQL(
                    "INSERT INTO memberships VALUES (1, 1, 'Monthly', $fixedToday, ${fixedToday + 30}, 1100.0, 1000)"
                )
                db.execSQL(
                    "INSERT INTO payments VALUES (1, 1, 1, 1100.0, 'UPI', $fixedToday, 'TXNOLD1', 'Paid', 1000)"
                )
                db.execSQL(
                    "INSERT INTO library_info VALUES (1, 'The Archivers Library', 'Owner', '9999999999', 'Main Road', 60, 1100.0, 'lib@upi')"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()

        // Open with Room v6 + MIGRATION_1_2..MIGRATION_5_6 + SECURITY_CALLBACK
        val migratedDb = Room.databaseBuilder(context, ArchiversDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                ArchiversDatabase.MIGRATION_1_2,
                ArchiversDatabase.MIGRATION_2_3,
                ArchiversDatabase.MIGRATION_3_4,
                ArchiversDatabase.MIGRATION_4_5,
                ArchiversDatabase.MIGRATION_5_6,
                ArchiversDatabase.MIGRATION_6_7
            )
            .addCallback(ArchiversDatabase.SECURITY_CALLBACK)
            .allowMainThreadQueries()
            .build()
        val migratedRepo = LibraryRepository(
            dao = migratedDb.libraryDao(),
            todayProvider = { fixedToday },
            nowMillisProvider = { fakeNowMillis },
            pinIterations = 2_000
        )

        val migratedStudents = migratedRepo.studentSummaries.first()
        assertEquals(1, migratedStudents.size)
        assertEquals("Legacy Member", migratedStudents.first().student.fullName)
        assertEquals(listOf(ShiftTime.MORNING), migratedStudents.first().student.shiftTimes)
        assertEquals(1100.0, migratedStudents.first().totalFee, 0.01)
        assertEquals(1100.0, migratedStudents.first().totalPaid, 0.01)
        assertEquals(0.0, migratedStudents.first().currentMembership!!.membership.discountAmount, 0.01)
        val migratedPayment = migratedStudents.first().allPayments.single()
        assertEquals("Legacy Member", migratedPayment.studentName)
        assertEquals("AL-01", migratedPayment.registrationNumber)
        assertEquals(PaymentCategory.DUES_CLEARANCE, migratedPayment.paymentCategory)
        assertFalse(migratedPayment.isDeletedStudent)

        // Save new shift prices & Security PIN, close DB, and reopen to verify persistence across restart
        migratedRepo.saveLibraryInfo(
            migratedRepo.libraryInfo.first().copy(
                morningShiftPrice = 800.0,
                noonShiftPrice = 600.0,
                afternoonShiftPrice = 650.0,
                eveningShiftPrice = 700.0,
                fullDayShiftPrice = 1800.0
            )
        )
        assertTrue(migratedRepo.setupInitialSecurityPin("246810", "246810") is PinOperationResult.Success)
        migratedDb.close()

        val reopenedDb = Room.databaseBuilder(context, ArchiversDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                ArchiversDatabase.MIGRATION_1_2,
                ArchiversDatabase.MIGRATION_2_3,
                ArchiversDatabase.MIGRATION_3_4,
                ArchiversDatabase.MIGRATION_4_5,
                ArchiversDatabase.MIGRATION_5_6,
                ArchiversDatabase.MIGRATION_6_7
            )
            .addCallback(ArchiversDatabase.SECURITY_CALLBACK)
            .allowMainThreadQueries()
            .build()
        val reopenedRepo = LibraryRepository(
            dao = reopenedDb.libraryDao(),
            todayProvider = { fixedToday },
            nowMillisProvider = { fakeNowMillis },
            pinIterations = 2_000
        )
        val reopenedInfo = reopenedRepo.libraryInfo.first()
        assertEquals(800.0, reopenedInfo.morningShiftPrice, 0.01)
        assertEquals(600.0, reopenedInfo.noonShiftPrice, 0.01)
        assertEquals(650.0, reopenedInfo.afternoonShiftPrice, 0.01)
        assertEquals(700.0, reopenedInfo.eveningShiftPrice, 0.01)
        assertEquals(1800.0, reopenedInfo.fullDayShiftPrice, 0.01)
        assertEquals(1, reopenedRepo.studentSummaries.first().size)
        assertEquals(103, reopenedRepo.seatStates.first().size)
        assertTrue(reopenedRepo.securityPinStatus.first().isConfigured)
        assertTrue(reopenedRepo.verifySecurityPin("246810") is PinOperationResult.Success)
        reopenedDb.close()
        dbFile.delete()
    }

    @Test
    fun `full student lifecycle payments renewal reports protection and backup restore`() = runBlocking {
        // 1. Add student with partial UPI payment (Total 1500, Paid 1000 -> Due 500)
        val studentId = repository.addStudent(
            fullName = "Aarav Sharma",
            mobileNumber = "9876543210",
            registrationNumber = "AL-101",
            seatNumber = "A-04",
            shiftTimes = listOf(ShiftTime.MORNING),
            notes = "Morning batch",
            assignMembership = true,
            planLabel = "Monthly",
            startEpochDay = fixedToday - 25L,
            expiryEpochDay = fixedToday, // Expiring today!
            totalFee = 1500.0,
            initialPaidAmount = 1000.0,
            paymentMode = PaymentMode.UPI,
            paymentEpochDay = fixedToday,
            upiTransactionId = "UPI44556677",
            paymentNote = "Part 1"
        )

        val detailAfterAdd = repository.observeStudentDetail(studentId).first()!!
        assertEquals(listOf(ShiftTime.MORNING), detailAfterAdd.student.shiftTimes)
        assertEquals(MembershipStatus.EXPIRING_SOON, detailAfterAdd.status)
        assertTrue(detailAfterAdd.isExpiringToday)
        assertEquals(500.0, detailAfterAdd.totalDue, 0.01)
        val initialPayment = detailAfterAdd.allPayments.single()
        assertEquals(PaymentCategory.NEW_MEMBERSHIP, initialPayment.paymentCategory)
        assertEquals("Aarav Sharma", initialPayment.studentName)
        assertEquals("AL-101", initialPayment.registrationNumber)

        // Update shift time to multi-shift and verify persistence
        repository.updateStudent(
            studentId = studentId,
            fullName = "Aarav Sharma",
            mobileNumber = "9876543210",
            registrationNumber = "AL-101",
            seatNumber = "A-04",
            shiftTimes = listOf(ShiftTime.MORNING, ShiftTime.EVENING),
            notes = "Updated to dual shift"
        )
        assertEquals(
            listOf(ShiftTime.MORNING, ShiftTime.EVENING),
            repository.observeStudentDetail(studentId).first()!!.student.shiftTimes
        )

        val stats = repository.dashboardStats.first()
        assertEquals(1, stats.totalStudents)
        assertEquals(1, stats.activeMemberships)
        assertEquals(1, stats.expiringTodayCount)
        assertEquals(500.0, stats.totalDueAmount, 0.01)
        assertEquals(1000.0, stats.todaysCollection, 0.01)

        // 2. Record second partial/final payment via Cash -> recorded as Dues Clearance
        val membershipId = detailAfterAdd.currentMembership!!.membership.id
        repository.recordPayment(
            studentId = studentId,
            membershipId = membershipId,
            amount = 500.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            note = "Balance cleared"
        )

        val detailAfterPay = repository.observeStudentDetail(studentId).first()!!
        assertEquals(1500.0, detailAfterPay.totalPaid, 0.01)
        assertEquals(0.0, detailAfterPay.totalDue, 0.01)
        assertEquals(2, detailAfterPay.allPayments.size)
        val duesClearancePayment = detailAfterPay.allPayments.first { it.paymentMode == PaymentMode.CASH }
        assertEquals(PaymentCategory.DUES_CLEARANCE, duesClearancePayment.paymentCategory)
        assertEquals("Aarav Sharma", duesClearancePayment.studentName)
        assertEquals("AL-101", duesClearancePayment.registrationNumber)
        assertEquals(500.0, duesClearancePayment.amount, 0.01)
        assertEquals(fixedToday, duesClearancePayment.paymentEpochDay)

        // 3. Renew membership with discount (Total 1500 - Discount 200 = Final Payable 1300) and partial ₹300 payment -> Renewal
        repository.renewMembership(
            studentId = studentId,
            planLabel = "Monthly",
            startEpochDay = fixedToday + 1L,
            expiryEpochDay = DateUtils.addMonths(fixedToday + 1L, 1),
            totalFee = 1300.0,
            discountAmount = 200.0,
            initialPaidAmount = 300.0,
            paymentMode = PaymentMode.UPI,
            paymentEpochDay = fixedToday,
            upiTransactionId = "UPIRENEW99",
            paymentNote = "Renewal advance"
        )

        val detailAfterRenew = repository.observeStudentDetail(studentId).first()!!
        assertEquals(2, detailAfterRenew.membershipHistory.size)
        assertEquals(MembershipStatus.ACTIVE, detailAfterRenew.status)
        assertEquals(1000.0, detailAfterRenew.totalDue, 0.01)
        assertEquals(200.0, detailAfterRenew.currentMembership!!.membership.discountAmount, 0.01)
        assertEquals(3, detailAfterRenew.allPayments.size)
        val renewalPayment = detailAfterRenew.allPayments.first { it.upiTransactionId == "UPIRENEW99" }
        assertEquals(PaymentCategory.RENEWAL, renewalPayment.paymentCategory)
        assertEquals("Aarav Sharma", renewalPayment.studentName)
        assertEquals("AL-101", renewalPayment.registrationNumber)
        assertEquals(300.0, renewalPayment.amount, 0.01)
        assertEquals(PaymentMode.UPI, renewalPayment.paymentMode)
        assertEquals(fixedToday, renewalPayment.paymentEpochDay)

        // 4. Verify Reports snapshot
        val report = repository.observeReportSnapshot(
            MutableStateFlow(fixedToday),
            MutableStateFlow(2026 to 11)
        ).first()
        assertEquals(1800.0, report.dailyTotal, 0.01)
        assertEquals(1300.0, report.dailyUpi, 0.01)
        assertEquals(500.0, report.dailyCash, 0.01)
        assertEquals(1800.0, report.monthlyTotal, 0.01)
        assertEquals(1000.0, report.totalOutstandingDue, 0.01)

        // 5. Verify Payment History Protection blocks student deletion
        val deleteAttempt = repository.deleteStudentProtected(studentId)
        assertTrue(deleteAttempt is DeleteStudentResult.BlockedByPayments)
        val blocked = deleteAttempt as DeleteStudentResult.BlockedByPayments
        assertEquals(3, blocked.paymentCount)
        assertEquals(1800.0, blocked.totalPaid, 0.01)

        // 6. Add an unpaid student and verify clean deletion works
        val unpaidId = repository.addStudent(
            fullName = "Temp Student",
            mobileNumber = "9000000000",
            registrationNumber = "AL-999",
            seatNumber = "B-01",
            shiftTimes = listOf(ShiftTime.EVENING),
            notes = "",
            assignMembership = false,
            planLabel = "",
            startEpochDay = fixedToday,
            expiryEpochDay = fixedToday,
            totalFee = 0.0,
            initialPaidAmount = 0.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            paymentNote = ""
        )
        assertEquals(DeleteStudentResult.Deleted, repository.deleteStudentProtected(unpaidId))

        // 7. Backup & Restore + CSV export verification including 5 shift prices & discountAmount
        repository.saveLibraryInfo(
            LibraryInfoEntity(
                id = 1,
                libraryName = "The Archivers Library",
                ownerName = "Rajesh Verma",
                totalSeats = 60,
                morningShiftPrice = 800.0,
                noonShiftPrice = 600.0,
                afternoonShiftPrice = 650.0,
                eveningShiftPrice = 700.0,
                fullDayShiftPrice = 1800.0
            )
        )
        val backupJson = repository.createBackupJson()
        val preview = repository.parseBackupPreview(backupJson)
        assertEquals(1, preview.studentCount)
        assertEquals(2, preview.membershipCount)
        assertEquals(3, preview.paymentCount)

        val studentsCsv = repository.exportStudentsCsv()
        assertTrue(studentsCsv.contains("Shift Time"))
        assertTrue(studentsCsv.contains("Discount (INR)"))
        assertTrue(studentsCsv.contains("Morning + Evening"))
        assertTrue(studentsCsv.contains("Aarav Sharma"))
        assertTrue(studentsCsv.contains("AL-101"))

        val paymentsCsv = repository.exportPaymentsCsv()
        assertTrue(paymentsCsv.contains("Transaction Type"))
        assertTrue(paymentsCsv.contains("New Membership"))
        assertTrue(paymentsCsv.contains("Dues Clearance"))
        assertTrue(paymentsCsv.contains("Renewal"))
        assertTrue(paymentsCsv.contains("UPI44556677"))
        assertTrue(paymentsCsv.contains("UPIRENEW99"))
        assertTrue(paymentsCsv.contains("17/11/2026"))

        // Wipe tables and restore
        db.libraryDao().clearPayments()
        db.libraryDao().clearMemberships()
        db.libraryDao().clearStudents()
        assertEquals(0, repository.studentSummaries.first().size)

        repository.restoreFromBackupJson(backupJson)
        val restoredStudents = repository.studentSummaries.first()
        assertEquals(1, restoredStudents.size)
        assertEquals("Aarav Sharma", restoredStudents.first().student.fullName)
        assertEquals(listOf(ShiftTime.MORNING, ShiftTime.EVENING), restoredStudents.first().student.shiftTimes)
        val restoredPayments = restoredStudents.first().allPayments
        assertEquals(3, restoredPayments.size)
        assertTrue(restoredPayments.any { it.paymentCategory == PaymentCategory.NEW_MEMBERSHIP && it.studentName == "Aarav Sharma" })
        assertTrue(restoredPayments.any { it.paymentCategory == PaymentCategory.DUES_CLEARANCE && it.studentName == "Aarav Sharma" })
        assertTrue(restoredPayments.any { it.paymentCategory == PaymentCategory.RENEWAL && it.studentName == "Aarav Sharma" && it.registrationNumber == "AL-101" })
        assertEquals(200.0, restoredStudents.first().currentMembership!!.membership.discountAmount, 0.01)
        val restoredInfo = repository.libraryInfo.first()
        assertEquals("Rajesh Verma", restoredInfo.ownerName)
        assertEquals(800.0, restoredInfo.morningShiftPrice, 0.01)
        assertEquals(1800.0, restoredInfo.fullDayShiftPrice, 0.01)

        // 8. Deleting a student preserves all historical payment records marked as Deleted Student
        val restoredId = restoredStudents.first().student.id
        repository.deleteStudentPreservingPayments(restoredId)
        assertEquals(0, repository.studentSummaries.first().size)
        val preservedPayments = repository.allPaymentDetails.first()
        assertEquals(3, preservedPayments.size)
        assertTrue(preservedPayments.all { it.isDeletedStudent && it.payment.studentId == null })
        assertTrue(preservedPayments.all { it.studentName == "Aarav Sharma" && it.registrationNumber == "AL-101" })

        val reportAfterDelete = repository.observeReportSnapshot(
            MutableStateFlow(fixedToday),
            MutableStateFlow(2026 to 11)
        ).first()
        assertEquals(1800.0, reportAfterDelete.allTimeTotal, 0.01)
        assertEquals(0.0, reportAfterDelete.totalOutstandingDue, 0.01)

        val csvAfterDelete = repository.exportPaymentsCsv()
        assertTrue(csvAfterDelete.contains("Deleted Student"))
        assertTrue(csvAfterDelete.contains("Aarav Sharma"))
    }

    @Test
    fun `pin hashing lockout change authorized edits deletes and immutable audit log triggers`() = runBlocking {
        // 1. Add student with initial payment
        val studentId = repository.addStudent(
            fullName = "Kabir Mehta",
            mobileNumber = "9876501122",
            registrationNumber = "AL-501",
            seatNumber = "D-07",
            shiftTimes = listOf(ShiftTime.MORNING),
            notes = "",
            assignMembership = true,
            planLabel = "Monthly",
            startEpochDay = fixedToday,
            expiryEpochDay = DateUtils.addMonths(fixedToday, 1),
            totalFee = 1200.0,
            initialPaidAmount = 700.0,
            paymentMode = PaymentMode.UPI,
            paymentEpochDay = fixedToday,
            upiTransactionId = "UPIUNIQUE501",
            paymentNote = "First payment"
        )
        val paymentId = repository.observeStudentDetail(studentId).first()!!.allPayments.single().id

        // Duplicate UPI transaction reference must be rejected
        try {
            repository.recordPayment(
                studentId = studentId,
                membershipId = repository.observeStudentDetail(studentId).first()!!.currentMembership!!.membership.id,
                amount = 100.0,
                paymentMode = PaymentMode.UPI,
                paymentEpochDay = fixedToday,
                upiTransactionId = "UPIUNIQUE501",
                note = "Dup attempt"
            )
            fail("Expected duplicate UPI reference to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("already exists", ignoreCase = true))
        }

        // Initial CREATED audit log entry recorded automatically
        val initialLogs = repository.auditLogs.first()
        assertEquals(1, initialLogs.size)
        assertEquals(PaymentAuditAction.CREATED, initialLogs.single().action)
        assertEquals(700.0, initialLogs.single().originalAmount, 0.01)

        // 2. First-time PIN setup validates format & confirmation, stores salted hash (never plaintext)
        assertTrue(repository.setupInitialSecurityPin("1234", "1234") is PinOperationResult.Error)
        assertTrue(repository.setupInitialSecurityPin("135790", "135791") is PinOperationResult.Error)
        assertTrue(repository.setupInitialSecurityPin("135790", "135790") is PinOperationResult.Success)
        val pinEntity = db.libraryDao().getSecurityPinOnce()!!
        assertNotEquals("135790", pinEntity.pinHashHex)
        assertTrue(pinEntity.pinHashHex.length == 64)
        assertTrue(pinEntity.saltHex.length == 32)
        assertTrue(repository.setupInitialSecurityPin("999999", "999999") is PinOperationResult.Error)

        // 3. Authorized edit rejects wrong PIN, succeeds with valid PIN, updates reports & logs diff
        val unauthorizedEdit = repository.updatePaymentAuthorized(
            securityPin = "000000",
            paymentId = paymentId,
            amount = 900.0,
            paymentMode = PaymentMode.CASH,
            paymentCategory = PaymentCategory.NEW_MEMBERSHIP,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            note = "Unauthorized"
        )
        assertTrue(unauthorizedEdit is PaymentMutationResult.AuthFailed)
        assertEquals(700.0, repository.observeStudentDetail(studentId).first()!!.totalPaid, 0.01)

        fakeNowMillis += 10_000L
        val authorizedEdit = repository.updatePaymentAuthorized(
            securityPin = "135790",
            paymentId = paymentId,
            amount = 950.0,
            paymentMode = PaymentMode.CASH,
            paymentCategory = PaymentCategory.DUES_CLEARANCE,
            paymentEpochDay = fixedToday - 1L,
            upiTransactionId = "",
            note = "Corrected amount"
        )
        assertTrue(authorizedEdit is PaymentMutationResult.Success)
        val afterEditDetail = repository.observeStudentDetail(studentId).first()!!
        assertEquals(950.0, afterEditDetail.totalPaid, 0.01)
        assertEquals(250.0, afterEditDetail.totalDue, 0.01)
        val afterEditReport = repository.observeReportSnapshot(
            MutableStateFlow(fixedToday),
            MutableStateFlow(2026 to 11)
        ).first()
        assertEquals(950.0, afterEditReport.allTimeCash, 0.01)
        assertEquals(0.0, afterEditReport.allTimeUpi, 0.01)
        assertEquals(250.0, afterEditReport.totalOutstandingDue, 0.01)

        val changedLog = repository.auditLogs.first().first { it.action == PaymentAuditAction.CHANGED }
        assertEquals("Kabir Mehta", changedLog.studentName)
        assertEquals("AL-501", changedLog.registrationNumber)
        assertEquals(700.0, changedLog.originalAmount, 0.01)
        assertEquals(950.0, changedLog.updatedAmount!!, 0.01)
        assertTrue(changedLog.modificationDetails.contains("700"))
        assertTrue(changedLog.modificationDetails.contains("950"))

        // 4. Change PIN requires current PIN verification
        assertTrue(repository.changeSecurityPin("000000", "246802", "246802") is PinOperationResult.Error)
        assertTrue(repository.changeSecurityPin("135790", "246802", "246802") is PinOperationResult.Success)
        assertTrue(repository.verifySecurityPin("135790") is PinOperationResult.Error)
        assertTrue(repository.verifySecurityPin("246802") is PinOperationResult.Success)

        // 5. Authorized delete rejects wrong PIN, succeeds with new PIN, updates totals & retains audit entry
        val badDelete = repository.deletePaymentAuthorized("135790", paymentId, "Old PIN")
        assertTrue(badDelete is PaymentMutationResult.AuthFailed)
        assertEquals(1, repository.allPaymentDetails.first().size)

        fakeNowMillis += 10_000L
        val goodDelete = repository.deletePaymentAuthorized("246802", paymentId, "Entered by mistake")
        assertTrue(goodDelete is PaymentMutationResult.Success)
        assertEquals(0, repository.allPaymentDetails.first().size)
        val afterDeletePaymentDetail = repository.observeStudentDetail(studentId).first()!!
        assertEquals(0.0, afterDeletePaymentDetail.totalPaid, 0.01)
        assertEquals(1200.0, afterDeletePaymentDetail.totalDue, 0.01)

        val deletedLog = repository.auditLogs.first().first { it.action == PaymentAuditAction.DELETED }
        assertEquals("Kabir Mehta", deletedLog.studentName)
        assertEquals(950.0, deletedLog.originalAmount, 0.01)
        assertNull(deletedLog.updatedAmount)
        assertTrue(deletedLog.modificationDetails.contains("Entered by mistake"))

        // 6. Database triggers block UPDATE and DELETE on payment_audit_logs
        try {
            db.openHelper.writableDatabase.execSQL("UPDATE payment_audit_logs SET originalAmount = 1.0")
            fail("Expected SQLite immutability trigger to block UPDATE on payment_audit_logs")
        } catch (expected: Exception) {
            assertTrue(expected.message!!.contains("immutable", ignoreCase = true))
        }
        try {
            db.openHelper.writableDatabase.execSQL("DELETE FROM payment_audit_logs")
            fail("Expected SQLite immutability trigger to block DELETE on payment_audit_logs")
        } catch (expected: Exception) {
            assertTrue(expected.message!!.contains("cannot be deleted", ignoreCase = true))
        }

        // 7. Direct SQLite student deletion trigger also preserves payment snapshot
        repository.recordPayment(
            studentId = studentId,
            membershipId = afterDeletePaymentDetail.currentMembership!!.membership.id,
            amount = 400.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            note = "Direct trigger check"
        )
        db.openHelper.writableDatabase.execSQL("DELETE FROM students WHERE id = $studentId")
        val triggerPreserved = repository.allPaymentDetails.first().single()
        assertTrue(triggerPreserved.isDeletedStudent)
        assertNull(triggerPreserved.payment.studentId)
        assertEquals("Kabir Mehta", triggerPreserved.studentName)
        assertEquals(400.0, triggerPreserved.payment.amount, 0.01)

        // 8. 5 consecutive failed PIN attempts trigger lockout
        var lastResult: PinOperationResult? = null
        repeat(5) {
            lastResult = repository.verifySecurityPin("111111")
        }
        assertTrue(lastResult is PinOperationResult.Locked)
        val lockedDuringWindow = repository.verifySecurityPin("246802")
        assertTrue(lockedDuringWindow is PinOperationResult.Locked)
        fakeNowMillis += 31_000L
        assertTrue(repository.verifySecurityPin("246802") is PinOperationResult.Success)
    }

    @Test
    fun `seat management 103 fixed seats dot colors full day conflicts student deletion and backup restore`() = runBlocking {
        // 1. Exactly 103 fixed sequential seats 01..103 with 5 grey dots each
        val initialSeats = repository.seatStates.first()
        assertEquals(103, initialSeats.size)
        assertEquals("01", initialSeats.first().seatLabel)
        assertEquals("09", initialSeats[8].seatLabel)
        assertEquals("10", initialSeats[9].seatLabel)
        assertEquals("99", initialSeats[98].seatLabel)
        assertEquals("100", initialSeats[99].seatLabel)
        assertEquals("103", initialSeats.last().seatLabel)
        assertEquals(
            listOf(ShiftTime.MORNING, ShiftTime.NOON, ShiftTime.AFTERNOON, ShiftTime.EVENING, ShiftTime.FULL_DAY),
            initialSeats.first().slots.map { it.shift }
        )
        assertTrue(initialSeats.all { seat -> seat.slots.all { it.dotColor == SeatDotColor.GREY } })

        // Add 2 active students + 1 payment for Alice
        val aliceId = repository.addStudent(
            fullName = "Alice Verma",
            mobileNumber = "9811001100",
            registrationNumber = "AL-001",
            seatNumber = "01",
            shiftTimes = listOf(ShiftTime.MORNING),
            notes = "",
            assignMembership = true,
            planLabel = "Monthly",
            startEpochDay = fixedToday,
            expiryEpochDay = DateUtils.addMonths(fixedToday, 1),
            totalFee = 1000.0,
            initialPaidAmount = 1000.0,
            paymentMode = PaymentMode.UPI,
            paymentEpochDay = fixedToday,
            upiTransactionId = "UPIALICE01",
            paymentNote = "Paid"
        )
        val bobId = repository.addStudent(
            fullName = "Bob Singh",
            mobileNumber = "9822002200",
            registrationNumber = "AL-002",
            seatNumber = "02",
            shiftTimes = listOf(ShiftTime.FULL_DAY),
            notes = "",
            assignMembership = false,
            planLabel = "",
            startEpochDay = fixedToday,
            expiryEpochDay = fixedToday,
            totalFee = 0.0,
            initialPaidAmount = 0.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            paymentNote = ""
        )

        // 2. Book Morning on Seat 01 for Alice -> Morning dot Yellow, others Grey
        assertTrue(repository.assignSeatShift(1, ShiftTime.MORNING, aliceId) is SeatBookingResult.Success)
        val seat01AfterMorning = repository.seatStates.first().first { it.seatNumber == 1 }
        assertEquals(SeatDotColor.YELLOW, seat01AfterMorning.dotColorFor(ShiftTime.MORNING))
        assertEquals(SeatDotColor.GREY, seat01AfterMorning.dotColorFor(ShiftTime.NOON))
        assertEquals(SeatDotColor.GREY, seat01AfterMorning.dotColorFor(ShiftTime.AFTERNOON))
        assertEquals(SeatDotColor.GREY, seat01AfterMorning.dotColorFor(ShiftTime.EVENING))
        assertEquals(SeatDotColor.GREY, seat01AfterMorning.dotColorFor(ShiftTime.FULL_DAY))
        assertEquals("Alice Verma", seat01AfterMorning.slotFor(ShiftTime.MORNING).studentName)
        assertEquals("AL-001", seat01AfterMorning.slotFor(ShiftTime.MORNING).registrationNumber)

        // 3. Double booking same seat & shift is rejected
        assertTrue(repository.assignSeatShift(1, ShiftTime.MORNING, bobId) is SeatBookingResult.Error)

        // 4. Student cross-seat same-shift conflict is rejected (Alice already has Morning on Seat 01)
        assertTrue(repository.assignSeatShift(5, ShiftTime.MORNING, aliceId) is SeatBookingResult.Error)

        // 5. Same student can book a different shift (Noon) on another or same seat
        assertTrue(repository.assignSeatShift(1, ShiftTime.NOON, bobId) is SeatBookingResult.Success)

        // 6. Full Day on Seat 01 is blocked while Morning & Noon are booked
        assertTrue(repository.assignSeatShift(1, ShiftTime.FULL_DAY, bobId) is SeatBookingResult.Error)

        // 7. Full Day on Seat 10 for Bob is blocked because Bob already has Noon on Seat 01
        assertTrue(repository.assignSeatShift(10, ShiftTime.FULL_DAY, bobId) is SeatBookingResult.Error)

        // 8. Release Bob's Noon on Seat 01 -> Seat 01 still keeps Alice's Morning intact
        assertTrue(repository.releaseSeatShift(1, ShiftTime.NOON) is SeatBookingResult.Success)
        val seat01AfterNoonRelease = repository.seatStates.first().first { it.seatNumber == 1 }
        assertEquals(SeatDotColor.YELLOW, seat01AfterNoonRelease.dotColorFor(ShiftTime.MORNING))
        assertEquals(SeatDotColor.GREY, seat01AfterNoonRelease.dotColorFor(ShiftTime.NOON))

        // 9. Book Full Day on Seat 103 for Bob -> ALL 5 dots turn GREEN & block individual shifts
        assertTrue(repository.assignSeatShift(103, ShiftTime.FULL_DAY, bobId) is SeatBookingResult.Success)
        val seat103FullDay = repository.seatStates.first().first { it.seatNumber == 103 }
        assertTrue(seat103FullDay.isFullDay)
        assertTrue(SeatUtils.SHIFT_ORDER.all { seat103FullDay.dotColorFor(it) == SeatDotColor.GREEN })
        assertTrue(repository.assignSeatShift(103, ShiftTime.MORNING, aliceId) is SeatBookingResult.Error)
        assertTrue(repository.assignSeatShift(103, ShiftTime.EVENING, aliceId) is SeatBookingResult.Error)
        // Bob with Full Day on 103 cannot book any shift on Seat 20
        assertTrue(repository.assignSeatShift(20, ShiftTime.AFTERNOON, bobId) is SeatBookingResult.Error)

        // 10. Cancel Full Day on Seat 103 -> all 5 dots revert to Grey; Seat 01 remains untouched
        assertTrue(repository.releaseSeatShift(103, ShiftTime.FULL_DAY) is SeatBookingResult.Success)
        val seat103AfterCancel = repository.seatStates.first().first { it.seatNumber == 103 }
        assertFalse(seat103AfterCancel.isFullDay)
        assertTrue(SeatUtils.SHIFT_ORDER.all { seat103AfterCancel.dotColorFor(it) == SeatDotColor.GREY })
        assertEquals(
            "Alice Verma",
            repository.seatStates.first().first { it.seatNumber == 1 }.slotFor(ShiftTime.MORNING).studentName
        )

        // 11. Deleting Alice preserves her payment history AND safely releases Seat 01 Morning
        val backupJson = repository.createBackupJson()
        repository.deleteStudentPreservingPayments(aliceId)
        val seat01AfterDelete = repository.seatStates.first().first { it.seatNumber == 1 }
        assertEquals(SeatDotColor.GREY, seat01AfterDelete.dotColorFor(ShiftTime.MORNING))
        assertNull(seat01AfterDelete.slotFor(ShiftTime.MORNING).studentId)
        val preservedPayment = repository.allPaymentDetails.first().single()
        assertTrue(preservedPayment.isDeletedStudent)
        assertEquals("Alice Verma", preservedPayment.studentName)
        assertEquals("AL-001", preservedPayment.registrationNumber)
        assertEquals(1000.0, preservedPayment.payment.amount, 0.01)

        // 12. Backup restore restores seat bookings accurately
        repository.restoreFromBackupJson(backupJson)
        val restoredSeat01 = repository.seatStates.first().first { it.seatNumber == 1 }
        assertEquals(SeatDotColor.YELLOW, restoredSeat01.dotColorFor(ShiftTime.MORNING))
        assertEquals("Alice Verma", restoredSeat01.slotFor(ShiftTime.MORNING).studentName)
    }

    @Test
    fun `file backed seat bookings persist across database close and reopen`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "test_seat_persistence.db")
        if (dbFile.exists()) dbFile.delete()

        val db1 = Room.databaseBuilder(context, ArchiversDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                ArchiversDatabase.MIGRATION_1_2,
                ArchiversDatabase.MIGRATION_2_3,
                ArchiversDatabase.MIGRATION_3_4,
                ArchiversDatabase.MIGRATION_4_5,
                ArchiversDatabase.MIGRATION_5_6,
                ArchiversDatabase.MIGRATION_6_7
            )
            .addCallback(ArchiversDatabase.SECURITY_CALLBACK)
            .allowMainThreadQueries()
            .build()
        val repo1 = LibraryRepository(db1.libraryDao(), todayProvider = { fixedToday }, pinIterations = 2_000)
        val sid = repo1.addStudent(
            fullName = "Neha Kulkarni",
            mobileNumber = "9833003300",
            registrationNumber = "AL-055",
            seatNumber = "42",
            shiftTimes = listOf(ShiftTime.FULL_DAY),
            notes = "",
            assignMembership = false,
            planLabel = "",
            startEpochDay = fixedToday,
            expiryEpochDay = fixedToday,
            totalFee = 0.0,
            initialPaidAmount = 0.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = fixedToday,
            upiTransactionId = "",
            paymentNote = ""
        )
        assertTrue(repo1.assignSeatShift(42, ShiftTime.FULL_DAY, sid) is SeatBookingResult.Success)
        db1.close()

        val db2 = Room.databaseBuilder(context, ArchiversDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                ArchiversDatabase.MIGRATION_1_2,
                ArchiversDatabase.MIGRATION_2_3,
                ArchiversDatabase.MIGRATION_3_4,
                ArchiversDatabase.MIGRATION_4_5,
                ArchiversDatabase.MIGRATION_5_6,
                ArchiversDatabase.MIGRATION_6_7
            )
            .addCallback(ArchiversDatabase.SECURITY_CALLBACK)
            .allowMainThreadQueries()
            .build()
        val repo2 = LibraryRepository(db2.libraryDao(), todayProvider = { fixedToday }, pinIterations = 2_000)
        val seat42 = repo2.seatStates.first().first { it.seatNumber == 42 }
        assertTrue(seat42.isFullDay)
        assertTrue(SeatUtils.SHIFT_ORDER.all { seat42.dotColorFor(it) == SeatDotColor.GREEN })
        assertEquals("Neha Kulkarni", seat42.slotFor(ShiftTime.FULL_DAY).studentName)
        assertEquals("AL-055", seat42.slotFor(ShiftTime.FULL_DAY).registrationNumber)
        db2.close()
        dbFile.delete()
    }
}
