package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LibraryInfoEntity
import com.example.data.model.PaymentMode
import com.example.data.model.ShiftTime
import com.example.data.model.StudentSummary
import com.example.ui.components.DatePickerField
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditStudentScreen(
    existingStudent: StudentSummary?,
    libraryInfo: LibraryInfoEntity,
    onBack: () -> Unit,
    onSaveNewStudent: (
        fullName: String,
        mobileNumber: String,
        registrationNumber: String,
        seatNumber: String,
        shiftTimes: List<ShiftTime>,
        notes: String,
        assignMembership: Boolean,
        planLabel: String,
        startEpochDay: Long,
        expiryEpochDay: Long,
        totalFee: Double,
        discountAmount: Double,
        initialPaidAmount: Double,
        paymentMode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        paymentNote: String
    ) -> Unit,
    onUpdateExistingStudent: (
        studentId: Long,
        fullName: String,
        mobileNumber: String,
        registrationNumber: String,
        seatNumber: String,
        shiftTimes: List<ShiftTime>,
        notes: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEdit = existingStudent != null
    val today = remember { DateUtils.todayEpochDay() }

    var fullName by remember(existingStudent) { mutableStateOf(existingStudent?.student?.fullName ?: "") }
    var mobileNumber by remember(existingStudent) { mutableStateOf(existingStudent?.student?.mobileNumber ?: "") }
    var registrationNumber by remember(existingStudent) { mutableStateOf(existingStudent?.student?.registrationNumber ?: "") }
    var seatNumber by remember(existingStudent) { mutableStateOf(existingStudent?.student?.seatNumber ?: "") }
    var shiftTimes by remember(existingStudent) {
        mutableStateOf(existingStudent?.student?.shiftTimes ?: listOf(ShiftTime.MORNING))
    }
    var notes by remember(existingStudent) { mutableStateOf(existingStudent?.student?.notes ?: "") }

    val presets = listOf("Monthly" to 1, "Three Months" to 3, "Annual" to 12)
    var assignMembership by remember { mutableStateOf(true) }
    var selectedPresetIndex by remember { mutableStateOf(0) }
    var planLabel by remember { mutableStateOf("Monthly") }
    var startEpochDay by remember { mutableStateOf(today) }
    var expiryEpochDay by remember { mutableStateOf(DateUtils.addMonths(today, 1)) }

    val initialAutoFee = remember(libraryInfo) {
        libraryInfo.calculatePlanFee(listOf(ShiftTime.MORNING), 1)
    }
    var totalFeeText by remember { mutableStateOf(CurrencyUtils.formatPriceInput(initialAutoFee)) }
    var discountAmountText by remember { mutableStateOf("") }
    var manualCustomFeeOverride by remember { mutableStateOf(false) }

    var recordPaymentNow by remember { mutableStateOf(true) }
    var paidAmountText by remember { mutableStateOf(CurrencyUtils.formatPriceInput(initialAutoFee)) }
    var manualPaidOverride by remember { mutableStateOf(false) }
    var paymentMode by remember { mutableStateOf(PaymentMode.UPI) }
    var paymentEpochDay by remember { mutableStateOf(today) }
    var upiTransactionId by remember { mutableStateOf("") }
    var paymentNote by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val monthlyShiftRate = libraryInfo.calculateMonthlyShiftPrice(shiftTimes)
    val autoCalculatedFee = if (selectedPresetIndex in presets.indices) {
        libraryInfo.calculatePlanFee(shiftTimes, presets[selectedPresetIndex].second)
    } else {
        libraryInfo.calculateCustomFee(shiftTimes, startEpochDay, expiryEpochDay)
    }

    val rawFeeValue = totalFeeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedDiscountRaw = if (discountAmountText.isBlank()) 0.0 else discountAmountText.toDoubleOrNull()
    val discountInlineError = when {
        discountAmountText.isNotBlank() && parsedDiscountRaw == null ->
            "Enter a valid discount amount"
        parsedDiscountRaw != null && parsedDiscountRaw < 0.0 ->
            "Discount amount cannot be negative"
        parsedDiscountRaw != null && parsedDiscountRaw > rawFeeValue ->
            "Discount cannot exceed total membership fee"
        else -> null
    }
    val validDiscountValue = (parsedDiscountRaw ?: 0.0).coerceIn(0.0, rawFeeValue)
    val finalPayableFee = com.example.data.local.MembershipEntity.calculateFinalPayableAmount(
        totalFee = rawFeeValue,
        discountAmount = validDiscountValue
    )

    LaunchedEffect(shiftTimes, selectedPresetIndex, startEpochDay, expiryEpochDay, libraryInfo) {
        if (!isEdit && !manualCustomFeeOverride) {
            totalFeeText = CurrencyUtils.formatPriceInput(autoCalculatedFee)
        }
    }

    LaunchedEffect(finalPayableFee, recordPaymentNow, manualPaidOverride) {
        if (!isEdit && recordPaymentNow && !manualPaidOverride) {
            paidAmountText = CurrencyUtils.formatPriceInput(finalPayableFee)
        }
    }

    val paidValue = if (recordPaymentNow) (paidAmountText.toDoubleOrNull() ?: 0.0) else 0.0
    val calculatedDue = (finalPayableFee - paidValue).coerceAtLeast(0.0)

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "Edit Student" else "Add Student",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NavyPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_button),
                            tint = NavyPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamBackground)
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Student Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errorMessage = null
                        },
                        label = { Text("Full Name *") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        colors = fieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_student_name")
                    )

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = {
                            mobileNumber = it
                            errorMessage = null
                        },
                        label = { Text("Mobile Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_student_mobile")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = registrationNumber,
                            onValueChange = {
                                registrationNumber = it
                                errorMessage = null
                            },
                            label = { Text("Reg. Number *") },
                            placeholder = { Text("e.g. AL-101") },
                            singleLine = true,
                            colors = fieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_registration_number")
                        )

                        OutlinedTextField(
                            value = seatNumber,
                            onValueChange = {
                                seatNumber = it
                                errorMessage = null
                            },
                            label = { Text("Seat No. *") },
                            placeholder = { Text("e.g. A-12") },
                            singleLine = true,
                            colors = fieldColors(),
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("input_seat_number")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Shift Time *",
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyPrimary
                        )
                        Text(
                            text = "Select one or multiple shifts (Full Day is standalone)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ShiftTime.entries.forEach { shift ->
                            val isSelected = shift in shiftTimes
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    shiftTimes = ShiftTime.toggleSelection(shiftTimes, shift)
                                    manualCustomFeeOverride = false
                                    manualPaidOverride = false
                                },
                                label = { Text(shift.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = GoldLightContainer,
                                    containerColor = CreamBackground,
                                    labelColor = NavyPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = OutlineWarm
                                ),
                                modifier = Modifier.testTag("shift_chip_${shift.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        maxLines = 2,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!isEdit) {
                OutlinedCard(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, OutlineWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Membership & Fee",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyPrimary
                                )
                                Text(
                                    text = "Auto-calculated from saved shift prices",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = assignMembership,
                                onCheckedChange = { assignMembership = it }
                            )
                        }

                        if (assignMembership) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                presets.forEachIndexed { index, (label, months) ->
                                    val tag = when (label) {
                                        "Monthly" -> "plan_chip_monthly"
                                        "Three Months" -> "plan_chip_three_months"
                                        else -> "plan_chip_annual"
                                    }
                                    FilterChip(
                                        selected = selectedPresetIndex == index,
                                        onClick = {
                                            selectedPresetIndex = index
                                            planLabel = label
                                            expiryEpochDay = DateUtils.addMonths(startEpochDay, months)
                                            manualCustomFeeOverride = false
                                            manualPaidOverride = false
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GoldLightContainer,
                                            selectedLabelColor = NavyPrimary
                                        ),
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                                FilterChip(
                                    selected = selectedPresetIndex == -1,
                                    onClick = {
                                        selectedPresetIndex = -1
                                        planLabel = "Custom"
                                        manualCustomFeeOverride = false
                                        manualPaidOverride = false
                                    },
                                    label = { Text("Custom") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldLightContainer,
                                        selectedLabelColor = NavyPrimary
                                    ),
                                    modifier = Modifier.testTag("plan_chip_custom")
                                )
                            }

                            DatePickerField(
                                label = "Start Date (DD/MM/YYYY)",
                                epochDay = startEpochDay,
                                onDateSelected = { picked ->
                                    startEpochDay = picked
                                    manualCustomFeeOverride = false
                                    manualPaidOverride = false
                                    if (selectedPresetIndex in presets.indices) {
                                        expiryEpochDay = DateUtils.addMonths(
                                            picked,
                                            presets[selectedPresetIndex].second
                                        )
                                    } else if (expiryEpochDay < picked) {
                                        expiryEpochDay = picked
                                    }
                                },
                                testTag = "add_start_date"
                            )

                            DatePickerField(
                                label = "Expiry Date (DD/MM/YYYY)",
                                epochDay = expiryEpochDay,
                                onDateSelected = { picked ->
                                    selectedPresetIndex = -1
                                    planLabel = "Custom"
                                    expiryEpochDay = picked
                                    manualCustomFeeOverride = false
                                    manualPaidOverride = false
                                },
                                testTag = "add_expiry_date"
                            )

                            Surface(
                                color = CreamElevated,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calculated_fee_summary")
                            ) {
                                val normalizedShifts = ShiftTime.normalize(shiftTimes)
                                val shiftBreakdown = normalizedShifts.joinToString(" + ") { shift ->
                                    "${shift.label} (${CurrencyUtils.formatInr(libraryInfo.priceForShift(shift))})"
                                }
                                val durationText = if (selectedPresetIndex in presets.indices) {
                                    val m = presets[selectedPresetIndex].second
                                    if (m == 3) {
                                        "$planLabel (3 months validity • Pay 2 months)"
                                    } else {
                                        "$planLabel ($m ${if (m == 1) "month" else "months"})"
                                    }
                                } else {
                                    val days = (expiryEpochDay - startEpochDay).coerceAtLeast(1L)
                                    "Custom ($days ${if (days == 1L) "day" else "days"})"
                                }
                                val isThreeMonthsOffer = selectedPresetIndex in presets.indices &&
                                    presets[selectedPresetIndex].second == 3
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = "Calculated Shift Fee Summary",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NavyPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Shifts: $shiftBreakdown",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = "Monthly Shift Rate: ${CurrencyUtils.formatInr(monthlyShiftRate)} • Plan: $durationText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NavyPrimary
                                    )
                                    if (isThreeMonthsOffer) {
                                        Text(
                                            text = if (monthlyShiftRate > 0.0) {
                                                "Offer: Buy 2 months, get 1 month free (Save ${CurrencyUtils.formatInr(monthlyShiftRate)})"
                                            } else {
                                                "Offer: Buy 2 months, get 1 month free"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldDeep,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("three_months_offer_banner")
                                        )
                                    }
                                    HorizontalDivider(
                                        color = OutlineSubtle,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Calculated Total Fee",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NavyPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = CurrencyUtils.formatInr(autoCalculatedFee),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = GoldDeep,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("calculated_total_fee_value")
                                        )
                                    }
                                    if (monthlyShiftRate <= 0.0) {
                                        Text(
                                            text = "Shift price is ₹0 in Settings. Configure prices in Settings or enter a fee below.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ExpiredCrimson
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = totalFeeText,
                                onValueChange = {
                                    totalFeeText = it
                                    manualCustomFeeOverride = true
                                    errorMessage = null
                                },
                                label = {
                                    Text(
                                        if (selectedPresetIndex == -1) {
                                            "Total Membership Fee (₹, adjustable) *"
                                        } else {
                                            "Total Membership Fee (₹) *"
                                        }
                                    )
                                },
                                prefix = { Text("₹ ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = fieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_total_fee")
                            )

                            OutlinedTextField(
                                value = discountAmountText,
                                onValueChange = {
                                    discountAmountText = it
                                    errorMessage = null
                                },
                                label = { Text("Discount Amount (₹)") },
                                placeholder = { Text("0") },
                                prefix = { Text("₹ ") },
                                isError = discountInlineError != null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = fieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_discount_amount")
                            )

                            if (discountInlineError != null) {
                                Text(
                                    text = discountInlineError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpiredCrimson,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("discount_error_text")
                                )
                            }

                            Surface(
                                color = CreamElevated,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, OutlineWarm),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fee_breakdown_card")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Total Fee",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = CurrencyUtils.formatInr(rawFeeValue),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = NavyPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("fee_breakdown_total")
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Discount Amount",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = if (validDiscountValue > 0.0) {
                                                "- ${CurrencyUtils.formatInr(validDiscountValue)}"
                                            } else {
                                                CurrencyUtils.formatInr(0.0)
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = if (validDiscountValue > 0.0) GoldDeep else TextMuted,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("fee_breakdown_discount")
                                        )
                                    }
                                    HorizontalDivider(color = OutlineSubtle)
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Final Payable Amount",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NavyPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = CurrencyUtils.formatInr(finalPayableFee),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = NavyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("fee_breakdown_final_payable")
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Record initial payment now",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NavyPrimary
                                )
                                Switch(
                                    checked = recordPaymentNow,
                                    onCheckedChange = { checked ->
                                        recordPaymentNow = checked
                                        if (checked && !manualPaidOverride) {
                                            paidAmountText = CurrencyUtils.formatPriceInput(finalPayableFee)
                                        }
                                    }
                                )
                            }

                            if (recordPaymentNow) {
                                OutlinedTextField(
                                    value = paidAmountText,
                                    onValueChange = {
                                        paidAmountText = it
                                        manualPaidOverride = true
                                        errorMessage = null
                                    },
                                    label = { Text("Paid Amount (₹, supports partial)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = fieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_initial_paid")
                                )

                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    PaymentMode.entries.forEachIndexed { index, modeItem ->
                                        SegmentedButton(
                                            selected = paymentMode == modeItem,
                                            onClick = { paymentMode = modeItem },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = PaymentMode.entries.size
                                            )
                                        ) {
                                            Text(modeItem.label)
                                        }
                                    }
                                }

                                if (paymentMode == PaymentMode.UPI) {
                                    OutlinedTextField(
                                        value = upiTransactionId,
                                        onValueChange = {
                                            upiTransactionId = it
                                            errorMessage = null
                                        },
                                        label = { Text("UPI Transaction ID *") },
                                        placeholder = { Text("e.g. 431298501234") },
                                        singleLine = true,
                                        colors = fieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_initial_upi_id")
                                    )
                                }

                                DatePickerField(
                                    label = "Payment Date (DD/MM/YYYY)",
                                    epochDay = paymentEpochDay,
                                    onDateSelected = { paymentEpochDay = it }
                                )

                                OutlinedTextField(
                                    value = paymentNote,
                                    onValueChange = { paymentNote = it },
                                    label = { Text("Payment Note (Optional)") },
                                    singleLine = true,
                                    colors = fieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (rawFeeValue > 0.0) {
                                Text(
                                    text = "Calculated Due: ${CurrencyUtils.formatInr(calculatedDue)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (calculatedDue > 0.0) ExpiredCrimson else GoldDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("calculated_due_text")
                                )
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExpiredCrimson,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = {
                    if (fullName.isBlank()) {
                        errorMessage = "Please enter the student's full name"
                        return@Button
                    }
                    if (mobileNumber.trim().length < 7) {
                        errorMessage = "Please enter a valid mobile number"
                        return@Button
                    }
                    if (registrationNumber.isBlank()) {
                        errorMessage = "Please enter a registration number"
                        return@Button
                    }
                    if (seatNumber.isBlank()) {
                        errorMessage = "Please enter a seat number"
                        return@Button
                    }

                    if (existingStudent != null) {
                        onUpdateExistingStudent(
                            existingStudent.student.id,
                            fullName,
                            mobileNumber,
                            registrationNumber,
                            seatNumber,
                            shiftTimes,
                            notes
                        )
                    } else {
                        if (assignMembership) {
                            if (expiryEpochDay < startEpochDay) {
                                errorMessage = "Expiry date cannot be before start date"
                                return@Button
                            }
                            val fee = totalFeeText.toDoubleOrNull()
                            if (fee == null || fee <= 0.0) {
                                errorMessage = "Please enter a valid membership fee"
                                return@Button
                            }
                            val discount = if (discountAmountText.isBlank()) {
                                0.0
                            } else {
                                discountAmountText.toDoubleOrNull()
                            }
                            if (discount == null || discount < 0.0) {
                                errorMessage = "Discount amount cannot be negative"
                                return@Button
                            }
                            if (discount > fee) {
                                errorMessage = "Discount cannot exceed total membership fee"
                                return@Button
                            }
                            val netPayableFee = com.example.data.local.MembershipEntity.calculateFinalPayableAmount(
                                totalFee = fee,
                                discountAmount = discount
                            )
                            val paid = if (recordPaymentNow) (paidAmountText.toDoubleOrNull() ?: 0.0) else 0.0
                            if (recordPaymentNow && paid < 0.0) {
                                errorMessage = "Paid amount cannot be negative"
                                return@Button
                            }
                            if (recordPaymentNow && paid > 0.0 && paymentMode == PaymentMode.UPI && upiTransactionId.isBlank()) {
                                errorMessage = "Please enter the UPI Transaction ID"
                                return@Button
                            }
                            onSaveNewStudent(
                                fullName,
                                mobileNumber,
                                registrationNumber,
                                seatNumber,
                                shiftTimes,
                                notes,
                                true,
                                planLabel,
                                startEpochDay,
                                expiryEpochDay,
                                netPayableFee,
                                discount,
                                paid,
                                paymentMode,
                                paymentEpochDay,
                                upiTransactionId,
                                paymentNote
                            )
                        } else {
                            onSaveNewStudent(
                                fullName,
                                mobileNumber,
                                registrationNumber,
                                seatNumber,
                                shiftTimes,
                                notes,
                                false,
                                "",
                                today,
                                today,
                                0.0,
                                0.0,
                                0.0,
                                PaymentMode.CASH,
                                today,
                                "",
                                ""
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_student_button")
            ) {
                Text(
                    text = if (isEdit) "Save Changes" else "Save Student",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NavyPrimary,
    unfocusedBorderColor = OutlineWarm,
    focusedContainerColor = SurfaceWhite,
    unfocusedContainerColor = SurfaceWhite
)
