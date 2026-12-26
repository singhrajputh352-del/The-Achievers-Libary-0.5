package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ArchiversDatabase
import com.example.data.repository.LibraryRepository
import com.example.ui.navigation.ArchiversAppRoot
import com.example.ui.theme.ArchiversLibraryTheme
import com.example.ui.viewmodel.LibraryViewModel
import com.example.data.model.PaymentMode
import com.example.data.model.ShiftTime
import com.example.util.DateUtils
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ArchiversUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: ArchiversDatabase
    private lateinit var viewModel: LibraryViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ArchiversDatabase::class.java)
            .addCallback(ArchiversDatabase.SECURITY_CALLBACK)
            .allowMainThreadQueries()
            .build()
        val repository = LibraryRepository(db.libraryDao(), pinIterations = 2_000)
        viewModel = LibraryViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `configure shift prices verify settings validation and add student with automatic shift pricing`() {
        composeRule.setContent {
            ArchiversLibraryTheme {
                ArchiversAppRoot(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // Dashboard displays library name and add student shortcut
        composeRule.onNodeWithText("The Archivers Library").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_add_student_button").assertIsDisplayed()

        // Navigate across tabs to Settings
        composeRule.onNodeWithTag("nav_students").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Student Directory").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Financial Reports").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Settings & Data").assertIsDisplayed()

        // Confirm old fixed Monthly Fee field is removed and new section is visible
        composeRule.onNodeWithText("Monthly Fee (₹)").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_price_morning"))
        composeRule.onNodeWithText("Shift-wise Membership Pricing (₹)").performScrollTo().assertIsDisplayed()

        // Verify negative price validation
        composeRule.onNodeWithTag("settings_price_morning").performScrollTo().performTextReplacement("-50")
        composeRule.onNodeWithTag("save_library_info_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_pricing_error").performScrollTo().assertIsDisplayed()

        // Enter all 5 shift prices and save
        composeRule.onNodeWithTag("settings_price_morning").performScrollTo().performTextReplacement("800")
        composeRule.onNodeWithTag("settings_price_noon").performScrollTo().performTextReplacement("600")
        composeRule.onNodeWithTag("settings_price_afternoon").performScrollTo().performTextReplacement("650")
        composeRule.onNodeWithTag("settings_price_evening").performScrollTo().performTextReplacement("700")
        composeRule.onNodeWithTag("settings_price_full_day").performScrollTo().performTextReplacement("1800")

        composeRule.onNodeWithTag("save_library_info_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Library information & shift prices saved")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(800.0, viewModel.libraryInfo.value.morningShiftPrice, 0.01)
        assertEquals(600.0, viewModel.libraryInfo.value.noonShiftPrice, 0.01)
        assertEquals(650.0, viewModel.libraryInfo.value.afternoonShiftPrice, 0.01)
        assertEquals(700.0, viewModel.libraryInfo.value.eveningShiftPrice, 0.01)
        assertEquals(1800.0, viewModel.libraryInfo.value.fullDayShiftPrice, 0.01)

        // Navigate away and back to Settings to confirm saved prices reload
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_price_morning"))
        composeRule.onNodeWithTag("settings_price_morning").performScrollTo().assertIsDisplayed()

        // Return to Home and tap Add Student shortcut
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_add_student_button").performClick()
        composeRule.waitForIdle()

        // Fill student basic details
        composeRule.onNodeWithTag("input_student_name").performTextInput("Priya Nair")
        composeRule.onNodeWithTag("input_student_mobile").performTextInput("9898989898")
        composeRule.onNodeWithTag("input_registration_number").performTextInput("AL-205")
        composeRule.onNodeWithTag("input_seat_number").performTextInput("C-12")

        // Default shift is Morning (₹800) with Monthly (1 month)
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹800")

        // Switch plan duration to Three Months -> Buy 2 get 1 free -> ₹1,600, Annual -> ₹9,600, back to Monthly -> ₹800
        composeRule.onNodeWithTag("plan_chip_three_months").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("three_months_offer_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹1,600")

        composeRule.onNodeWithTag("plan_chip_annual").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹9,600")

        composeRule.onNodeWithTag("plan_chip_monthly").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹800")

        // Add Evening shift -> Morning + Evening = ₹800 + ₹700 = ₹1,500
        composeRule.onNodeWithTag("shift_chip_evening").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹1,500")

        // Select Full Day -> treated separately, replaces Morning+Evening -> ₹1,800
        composeRule.onNodeWithTag("shift_chip_full_day").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹1,800")

        // Select Evening alone -> replaces Full Day -> ₹700, and combine with Morning -> ₹1,500
        composeRule.onNodeWithTag("shift_chip_evening").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹700")
        composeRule.onNodeWithTag("shift_chip_morning").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculated_total_fee_value").performScrollTo().assertTextEquals("₹1,500")

        // Verify Discount Option: initial breakdown shows ₹1,500 total, ₹0 discount, ₹1,500 final payable
        composeRule.onNodeWithTag("fee_breakdown_total").performScrollTo().assertTextEquals("₹1,500")
        composeRule.onNodeWithTag("fee_breakdown_discount").performScrollTo().assertTextEquals("₹0")
        composeRule.onNodeWithTag("fee_breakdown_final_payable").performScrollTo().assertTextEquals("₹1,500")

        // Negative discount shows error; exceeding discount shows error
        composeRule.onNodeWithTag("input_discount_amount").performScrollTo().performTextReplacement("-50")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discount_error_text").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("input_discount_amount").performScrollTo().performTextReplacement("2000")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discount_error_text").performScrollTo().assertIsDisplayed()

        // Valid discount ₹300 -> automatically updates Final Payable to ₹1,200 and paid amount to 1200
        composeRule.onNodeWithTag("input_discount_amount").performScrollTo().performTextReplacement("300")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fee_breakdown_total").performScrollTo().assertTextEquals("₹1,500")
        composeRule.onNodeWithTag("fee_breakdown_discount").performScrollTo().assertTextEquals("- ₹300")
        composeRule.onNodeWithTag("fee_breakdown_final_payable").performScrollTo().assertTextEquals("₹1,200")

        // Change discount to ₹200 -> automatically updates Final Payable to ₹1,300
        composeRule.onNodeWithTag("input_discount_amount").performScrollTo().performTextReplacement("200")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fee_breakdown_total").performScrollTo().assertTextEquals("₹1,500")
        composeRule.onNodeWithTag("fee_breakdown_discount").performScrollTo().assertTextEquals("- ₹200")
        composeRule.onNodeWithTag("fee_breakdown_final_payable").performScrollTo().assertTextEquals("₹1,300")

        // Complete UPI payment & save student
        composeRule.onNodeWithTag("input_initial_upi_id").performScrollTo().performTextInput("UPI99887766")
        composeRule.onNodeWithTag("save_student_button").performScrollTo().performClick()

        // Wait for Room background transaction + navigation to StudentDetailScreen
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Student Profile").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Student Profile").assertIsDisplayed()
        composeRule.onNodeWithText("Priya Nair").assertIsDisplayed()
        composeRule.onNodeWithText("AL-205").assertIsDisplayed()
        composeRule.onNodeWithText("Morning + Evening").assertIsDisplayed()
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("current_membership_card"))
        composeRule.onAllNodesWithText("₹1,500")[0].performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("- ₹200")[0].performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("₹1,300")[0].performScrollTo().assertIsDisplayed()

        // Verify initial New Membership badge in Payment History
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("payment_category_badge_new_membership"))
        composeRule.onNodeWithTag("payment_category_badge_new_membership").assertIsDisplayed()

        // Renew membership with partial UPI payment -> automatically recorded as "Renewal"
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("renew_membership_button"))
        composeRule.onNodeWithTag("renew_membership_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Renew Membership").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dialog_category_renewal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Amount Paid Now (₹, supports partial)").performScrollTo().performTextReplacement("800")
        composeRule.onNodeWithText("UPI Transaction ID *").performScrollTo().performTextInput("UPIRENEW1")
        composeRule.onNodeWithTag("confirm_renew_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("payment_category_badge_renewal")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("payment_category_badge_renewal"))
        composeRule.onNodeWithTag("payment_category_badge_renewal").assertIsDisplayed()

        // Record remaining ₹700 dues via Cash -> automatically recorded as "Dues Clearance"
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("record_payment_button"))
        composeRule.onNodeWithTag("record_payment_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dialog_category_dues_clearance").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dialog_category_dues_clearance").assertIsDisplayed()
        composeRule.onNodeWithTag("payment_mode_cash").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_payment_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("payment_category_badge_dues_clearance")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("payment_category_badge_dues_clearance"))
        composeRule.onNodeWithTag("payment_category_badge_dues_clearance").assertIsDisplayed()

        // Navigate back to Home -> Reports -> UPI & Cash Payment History and verify categories + filters
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Payment History").assertIsDisplayed()

        composeRule.onNodeWithTag("filter_category_renewal").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("payment_category_badge_renewal", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("payment_category_badge_dues_clearance", useUnmergedTree = true)
                .fetchSemanticsNodes().size
        )

        composeRule.onNodeWithTag("filter_category_dues_clearance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("payment_category_badge_dues_clearance", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("payment_category_badge_renewal", useUnmergedTree = true)
                .fetchSemanticsNodes().size
        )

        composeRule.onNodeWithTag("filter_category_all").performClick()
        composeRule.waitForIdle()

        // Return to Priya Nair's profile via Students tab and test protected delete flow
        composeRule.onNodeWithTag("nav_students").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Priya Nair").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Student Profile").fetchSemanticsNodes().isNotEmpty()
        }

        // Delete student via visible profile Delete button -> confirm -> LedgerProtectionDialog -> acknowledge & delete
        composeRule.onNodeWithTag("student_detail_lazy_column")
            .performScrollToNode(hasTestTag("profile_delete_student_button"))
        composeRule.onNodeWithTag("profile_delete_student_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete Student?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_student_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Delete Student? Payments Preserved").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("confirm_permanent_delete_checkbox").performClick()
        composeRule.onNodeWithTag("confirm_permanent_delete_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Student Directory").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify deleted student's payment history stays preserved in Reports marked Deleted Student
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("deleted_student_badge", useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule.onAllNodesWithText("Priya Nair")[0].assertIsDisplayed()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("The Archivers Library").assertIsDisplayed()
    }

    @Test
    fun `hidden 10 tap reveals admin options PIN gates change and delete payment and audit log retains entries`() = runBlocking {
        val repo = LibraryRepository(db.libraryDao(), pinIterations = 2_000)
        val today = DateUtils.todayEpochDay()
        val studentId = repo.addStudent(
            fullName = "Sanya Kapoor",
            mobileNumber = "9812345678",
            registrationNumber = "AL-777",
            seatNumber = "A-11",
            shiftTimes = listOf(ShiftTime.MORNING),
            notes = "",
            assignMembership = true,
            planLabel = "Monthly",
            startEpochDay = today,
            expiryEpochDay = DateUtils.addMonths(today, 1),
            totalFee = 1000.0,
            initialPaidAmount = 500.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = today,
            upiTransactionId = "",
            paymentNote = "Initial fee"
        )
        val paymentId = db.libraryDao().getPaymentsForStudentOnce(studentId).single().id

        composeRule.setContent {
            ArchiversLibraryTheme {
                ArchiversAppRoot(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // Navigate to Reports -> UPI & Cash
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_tab_1").performClick()
        composeRule.waitForIdle()

        // Admin options must be completely invisible initially
        composeRule.onNodeWithTag("hidden_payment_admin_panel").assertDoesNotExist()
        composeRule.onNodeWithText("Change Payment").assertDoesNotExist()
        composeRule.onNodeWithText("Delete Payment").assertDoesNotExist()

        // Tap Payment History heading 9 times -> still hidden
        repeat(9) {
            composeRule.onNodeWithTag("reports_payment_history_heading").performClick()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hidden_payment_admin_panel").assertDoesNotExist()

        // Leave tab and return -> counter must have reset!
        composeRule.onNodeWithTag("report_tab_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reports_payment_history_heading").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hidden_payment_admin_panel").assertDoesNotExist()

        // Tap 9 more times (10 total consecutively) -> reveals hidden options
        repeat(9) {
            composeRule.onNodeWithTag("reports_payment_history_heading").performClick()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hidden_payment_admin_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("hidden_change_payment_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hidden_delete_payment_button").assertIsDisplayed()

        // Tap Change on the payment row -> first time opens Security PIN setup
        composeRule.onNodeWithTag("reports_payment_history_list")
            .performScrollToNode(hasTestTag("ledger_change_payment_$paymentId"))
        composeRule.onNodeWithTag("ledger_change_payment_$paymentId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Set Up Payment Security PIN").assertIsDisplayed()

        composeRule.onNodeWithTag("pin_setup_input").performTextInput("123456")
        composeRule.onNodeWithTag("pin_setup_confirm_input").performTextInput("123456")
        composeRule.onNodeWithTag("pin_setup_submit_button").performClick()

        // Opens Edit Payment dialog -> change amount from ₹500 to ₹800 and save
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("edit_payment_amount_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("edit_payment_amount_input").performTextReplacement("800")
        composeRule.onNodeWithTag("save_edited_payment_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("edit_payment_amount_input").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("₹800").fetchSemanticsNodes().isNotEmpty()
        }

        // Wait for confirmation snackbar to clear so bottom row button is unobstructed by touch overlay
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.onAllNodesWithText("Payment updated and recorded in Activity Log")
                .fetchSemanticsNodes().isEmpty()
        }

        // Scroll payment card cleanly into view and tap Delete -> requires PIN verification every time
        composeRule.onNodeWithTag("reports_payment_history_list")
            .performScrollToNode(hasTestTag("ledger_delete_payment_$paymentId"))
        composeRule.onNodeWithTag("ledger_delete_payment_$paymentId")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Security PIN Required").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Security PIN Required").assertIsDisplayed()

        composeRule.onNodeWithTag("pin_verify_input").performTextInput("123456")
        composeRule.onNodeWithTag("pin_verify_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Delete Payment?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("delete_payment_reason_input").performTextInput("Test cleanup")
        composeRule.onNodeWithTag("confirm_delete_payment_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("payment_ledger_row_$paymentId").fetchSemanticsNodes().isEmpty()
        }

        // Open Payment Activity Log -> verify Created, Changed, and Deleted entries remain permanently
        composeRule.onNodeWithTag("reports_payment_history_list")
            .performScrollToNode(hasTestTag("open_audit_log_button"))
        composeRule.onNodeWithTag("open_audit_log_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Payment Activity Log").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("audit_filter_deleted").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_action_badge_deleted", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Sanya Kapoor").assertIsDisplayed()
        composeRule.onNodeWithText("₹800").assertIsDisplayed()

        // Navigate back to Settings and verify Change Security PIN option requires current PIN
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Change Security PIN").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pin_change_current_input").performTextInput("123456")
        composeRule.onNodeWithTag("pin_change_new_input").performTextInput("654321")
        composeRule.onNodeWithTag("pin_change_confirm_input").performTextInput("654321")
        composeRule.onNodeWithTag("pin_change_submit_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Payment Security PIN updated").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `seats tab displays 103 seats books shifts enforces full day rules and preserves state`(): Unit = runBlocking {
        val repo = LibraryRepository(db.libraryDao(), pinIterations = 2_000)
        val today = DateUtils.todayEpochDay()
        val studentId = repo.addStudent(
            fullName = "Riya Sharma",
            mobileNumber = "9844004400",
            registrationNumber = "AL-088",
            seatNumber = "01",
            shiftTimes = listOf(ShiftTime.MORNING),
            notes = "",
            assignMembership = false,
            planLabel = "",
            startEpochDay = today,
            expiryEpochDay = today,
            totalFee = 0.0,
            initialPaidAmount = 0.0,
            paymentMode = PaymentMode.CASH,
            paymentEpochDay = today,
            upiTransactionId = "",
            paymentNote = ""
        )

        composeRule.setContent {
            ArchiversLibraryTheme {
                ArchiversAppRoot(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // Existing tabs remain present alongside the new Seats tab
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_students").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_seats").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_reports").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()

        // Open Seats screen
        composeRule.onNodeWithTag("nav_seats").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Seat Management").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_card_01").assertIsDisplayed()

        // Verify all 5 shift dots exist above Seat 01 number
        composeRule.onNodeWithTag("seat_dot_01_morning", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("seat_dot_01_noon", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("seat_dot_01_afternoon", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("seat_dot_01_evening", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("seat_dot_01_full_day", useUnmergedTree = true).assertIsDisplayed()

        // Scroll grid to verify Seat 103 exists at the end
        composeRule.onNodeWithTag("seats_grid")
            .performScrollToNode(hasTestTag("seat_card_103"))
        composeRule.onNodeWithTag("seat_card_103").assertIsDisplayed()

        // Open Seat 103 bottom sheet and verify all 5 shifts
        composeRule.onNodeWithTag("seat_card_103").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("seat_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_shift_row_morning").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_shift_row_noon").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_shift_row_afternoon").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_shift_row_evening").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_shift_row_full_day").assertIsDisplayed()

        // Book Full Day for Riya Sharma
        composeRule.onNodeWithTag("shift_book_button_full_day").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("assign_seat_student_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("seat_picker_assign_btn_$studentId").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("seat_shift_student_full_day").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seat_shift_student_full_day").assertTextEquals("Riya Sharma")
        composeRule.onNodeWithTag("seat_shift_reg_full_day").assertTextEquals("Reg: AL-088")

        // All 4 individual shifts must be occupied & blocked by Full Day
        assertEquals(
            4,
            composeRule.onAllNodesWithText("Occupied by Full Day").fetchSemanticsNodes().size
        )

        // Cancel Full Day -> restores availability
        composeRule.onNodeWithTag("shift_release_button_full_day").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("shift_release_button_full_day").fetchSemanticsNodes().isEmpty()
        }

        // Now book Morning shift for Riya Sharma -> Full Day becomes blocked
        composeRule.onNodeWithTag("shift_book_button_morning").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("seat_picker_assign_btn_$studentId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("seat_shift_student_morning").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seat_shift_student_morning").assertTextEquals("Riya Sharma")
        composeRule.onNodeWithText("Resolve booked shifts first").performScrollTo().assertIsDisplayed()
    }
}
