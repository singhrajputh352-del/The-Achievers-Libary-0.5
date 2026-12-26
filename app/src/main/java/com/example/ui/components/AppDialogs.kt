package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.LibraryInfoEntity
import com.example.data.local.MembershipEntity
import com.example.data.model.BackupPreview
import com.example.data.model.MembershipWithPayments
import com.example.data.model.PaymentMode
import com.example.data.model.ShiftTime
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.TextMuted
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentDialog(
    studentName: String,
    membership: MembershipWithPayments,
    onDismiss: () -> Unit,
    onConfirmPayment: (
        amount: Double,
        mode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        note: String
    ) -> Unit
) {
    val due = membership.dueAmount
    var amountText by remember {
        mutableStateOf(if (due > 0.0) CurrencyUtils.formatInrInput(due) else "")
    }
    var mode by remember { mutableStateOf(PaymentMode.UPI) }
    var paymentDate by remember { mutableStateOf(DateUtils.todayEpochDay()) }
    var upiTxnId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val remainingAfter = (due - parsedAmount).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp),
        title = {
            Column {
                Text(
                    text = "Record Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NavyPrimary
                )
                Text(
                    text = "$studentName • ${membership.membership.planLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = "Category: Dues Clearance",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldDeep,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("dialog_category_dues_clearance")
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = CreamElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, OutlineWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text("Payable Fee", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(CurrencyUtils.formatInr(membership.membership.totalFee), fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Already Paid", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(CurrencyUtils.formatInr(membership.paidAmount), fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Balance Due", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    CurrencyUtils.formatInr(due),
                                    fontWeight = FontWeight.Bold,
                                    color = if (due > 0) ExpiredCrimson else NavyPrimary
                                )
                            }
                        }
                        if (membership.membership.discountAmount > 0.0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Total ${CurrencyUtils.formatInr(membership.membership.originalTotalFee)} − Discount ${CurrencyUtils.formatInr(membership.membership.discountAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldDeep
                            )
                        }
                    }
                }

                if (due > 0.0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = parsedAmount == due,
                            onClick = { amountText = CurrencyUtils.formatInrInput(due) },
                            label = { Text("Full (${CurrencyUtils.formatInr(due)})") }
                        )
                        val half = (due / 2.0)
                        if (half >= 1.0) {
                            FilterChip(
                                selected = parsedAmount == half,
                                onClick = { amountText = CurrencyUtils.formatInrInput(half) },
                                label = { Text("Half (${CurrencyUtils.formatInr(half)})") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text("Payment Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )

                Text("Payment Mode", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PaymentMode.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = mode == item,
                            onClick = {
                                mode = item
                                errorText = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = PaymentMode.entries.size
                            ),
                            modifier = Modifier.testTag("payment_mode_${item.name.lowercase()}")
                        ) {
                            Text(item.label)
                        }
                    }
                }

                if (mode == PaymentMode.UPI) {
                    OutlinedTextField(
                        value = upiTxnId,
                        onValueChange = {
                            upiTxnId = it
                            errorText = null
                        },
                        label = { Text("UPI Transaction ID *") },
                        placeholder = { Text("e.g. 431298501234") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_txn_input")
                    )
                }

                DatePickerField(
                    label = "Payment Date (DD/MM/YYYY)",
                    epochDay = paymentDate,
                    onDateSelected = { paymentDate = it },
                    testTag = "payment_date_field"
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (due > 0.0 && parsedAmount > 0.0) {
                    Text(
                        text = "Balance due after payment: ${CurrencyUtils.formatInr(remainingAfter)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorText = "Enter a valid payment amount greater than ₹0"
                        return@Button
                    }
                    if (mode == PaymentMode.UPI && upiTxnId.isBlank()) {
                        errorText = "Please enter the UPI Transaction ID"
                        return@Button
                    }
                    onConfirmPayment(amt, mode, paymentDate, upiTxnId.trim(), note.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RenewMembershipDialog(
    studentName: String,
    studentShifts: List<ShiftTime>,
    suggestedStartEpochDay: Long,
    libraryInfo: LibraryInfoEntity,
    onDismiss: () -> Unit,
    onConfirmRenewal: (
        planLabel: String,
        startEpochDay: Long,
        expiryEpochDay: Long,
        totalFee: Double,
        discountAmount: Double,
        initialPaidAmount: Double,
        mode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        note: String
    ) -> Unit
) {
    val presets = listOf("Monthly" to 1, "Three Months" to 3, "Annual" to 12)
    var selectedPresetIndex by remember { mutableStateOf(0) }
    var planLabel by remember { mutableStateOf("Monthly") }
    var startDate by remember { mutableStateOf(suggestedStartEpochDay) }
    var expiryDate by remember { mutableStateOf(DateUtils.addMonths(suggestedStartEpochDay, 1)) }
    val initialFee = remember(studentShifts, libraryInfo) {
        libraryInfo.calculatePlanFee(studentShifts, 1)
    }
    var feeText by remember { mutableStateOf(CurrencyUtils.formatPriceInput(initialFee)) }
    var discountText by remember { mutableStateOf("") }

    var collectPaymentNow by remember { mutableStateOf(true) }
    var paidText by remember { mutableStateOf(CurrencyUtils.formatPriceInput(initialFee)) }
    var manualPaidOverride by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(PaymentMode.UPI) }
    var paymentDate by remember { mutableStateOf(DateUtils.todayEpochDay()) }
    var upiTxnId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val rawFeeValue = feeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedDiscountRaw = if (discountText.isBlank()) 0.0 else discountText.toDoubleOrNull()
    val discountInlineError = when {
        discountText.isNotBlank() && parsedDiscountRaw == null ->
            "Enter a valid discount amount"
        parsedDiscountRaw != null && parsedDiscountRaw < 0.0 ->
            "Discount amount cannot be negative"
        parsedDiscountRaw != null && parsedDiscountRaw > rawFeeValue ->
            "Discount cannot exceed total membership fee"
        else -> null
    }
    val validDiscountValue = (parsedDiscountRaw ?: 0.0).coerceIn(0.0, rawFeeValue)
    val finalPayableFee = MembershipEntity.calculateFinalPayableAmount(
        totalFee = rawFeeValue,
        discountAmount = validDiscountValue
    )

    LaunchedEffect(finalPayableFee, collectPaymentNow, manualPaidOverride) {
        if (collectPaymentNow && !manualPaidOverride) {
            paidText = CurrencyUtils.formatPriceInput(finalPayableFee)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp),
        title = {
            Column {
                Text(
                    text = "Renew Membership",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NavyPrimary
                )
                Text(
                    text = "$studentName • ${ShiftTime.formatLabels(studentShifts)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Plan Duration", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEachIndexed { index, (label, months) ->
                        FilterChip(
                            selected = selectedPresetIndex == index,
                            onClick = {
                                selectedPresetIndex = index
                                planLabel = label
                                expiryDate = DateUtils.addMonths(startDate, months)
                                val suggestedFee = libraryInfo.calculatePlanFee(studentShifts, months)
                                feeText = CurrencyUtils.formatPriceInput(suggestedFee)
                                manualPaidOverride = false
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldLightContainer,
                                selectedLabelColor = NavyPrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = selectedPresetIndex == -1,
                        onClick = {
                            selectedPresetIndex = -1
                            planLabel = "Custom"
                            val suggestedFee = libraryInfo.calculateCustomFee(studentShifts, startDate, expiryDate)
                            feeText = CurrencyUtils.formatPriceInput(suggestedFee)
                            manualPaidOverride = false
                        },
                        label = { Text("Custom") }
                    )
                }

                DatePickerField(
                    label = "Start Date (DD/MM/YYYY)",
                    epochDay = startDate,
                    onDateSelected = { newStart ->
                        startDate = newStart
                        if (selectedPresetIndex in presets.indices) {
                            expiryDate = DateUtils.addMonths(newStart, presets[selectedPresetIndex].second)
                        } else {
                            if (expiryDate < newStart) expiryDate = newStart
                            val suggestedFee = libraryInfo.calculateCustomFee(studentShifts, startDate, expiryDate)
                            feeText = CurrencyUtils.formatPriceInput(suggestedFee)
                            manualPaidOverride = false
                        }
                    },
                    testTag = "renew_start_date"
                )

                DatePickerField(
                    label = "Expiry Date (DD/MM/YYYY)",
                    epochDay = expiryDate,
                    onDateSelected = { newExpiry ->
                        selectedPresetIndex = -1
                        planLabel = "Custom"
                        expiryDate = newExpiry
                        val suggestedFee = libraryInfo.calculateCustomFee(studentShifts, startDate, newExpiry)
                        feeText = CurrencyUtils.formatPriceInput(suggestedFee)
                        manualPaidOverride = false
                    },
                    testTag = "renew_expiry_date"
                )

                if (selectedPresetIndex in presets.indices && presets[selectedPresetIndex].second == 3) {
                    val monthlyRate = libraryInfo.calculateMonthlyShiftPrice(studentShifts)
                    Text(
                        text = if (monthlyRate > 0.0) {
                            "Offer applied: Buy 2 months, get 1 month free (Save ${CurrencyUtils.formatInr(monthlyRate)})"
                        } else {
                            "Offer applied: Buy 2 months, get 1 month free"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldDeep,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("renew_three_months_offer_banner")
                    )
                }

                OutlinedTextField(
                    value = feeText,
                    onValueChange = {
                        feeText = it
                        errorText = null
                    },
                    label = { Text("Total Membership Fee (₹) *") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("renew_total_fee_input")
                )

                OutlinedTextField(
                    value = discountText,
                    onValueChange = {
                        discountText = it
                        errorText = null
                    },
                    label = { Text("Discount Amount (₹)") },
                    placeholder = { Text("0") },
                    prefix = { Text("₹ ") },
                    isError = discountInlineError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("renew_discount_input")
                )

                if (discountInlineError != null) {
                    Text(
                        text = discountInlineError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson,
                        modifier = Modifier.testTag("renew_discount_error")
                    )
                }

                Surface(
                    color = CreamElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, OutlineWarm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("renew_fee_breakdown_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Total Fee", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            Text(
                                text = CurrencyUtils.formatInr(rawFeeValue),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = NavyPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("renew_fee_breakdown_total")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Discount Amount", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            Text(
                                text = if (validDiscountValue > 0.0) {
                                    "- ${CurrencyUtils.formatInr(validDiscountValue)}"
                                } else {
                                    CurrencyUtils.formatInr(0.0)
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (validDiscountValue > 0.0) GoldDeep else TextMuted,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("renew_fee_breakdown_discount")
                            )
                        }
                        HorizontalDivider(color = OutlineSubtle)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Final Payable Amount",
                                style = MaterialTheme.typography.labelLarge,
                                color = NavyPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = CurrencyUtils.formatInr(finalPayableFee),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = NavyPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("renew_fee_breakdown_final_payable")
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
                        text = "Record payment now",
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary
                    )
                    Switch(
                        checked = collectPaymentNow,
                        onCheckedChange = { checked ->
                            collectPaymentNow = checked
                            if (checked && !manualPaidOverride) {
                                paidText = CurrencyUtils.formatPriceInput(finalPayableFee)
                            }
                        }
                    )
                }

                if (collectPaymentNow) {
                    Text(
                        text = "Payment History Category: Renewal",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldDeep,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("dialog_category_renewal")
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = {
                            paidText = it
                            manualPaidOverride = true
                            errorText = null
                        },
                        label = { Text("Amount Paid Now (₹, supports partial)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PaymentMode.entries.forEachIndexed { index, item ->
                            SegmentedButton(
                                selected = mode == item,
                                onClick = { mode = item },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = PaymentMode.entries.size
                                )
                            ) {
                                Text(item.label)
                            }
                        }
                    }

                    if (mode == PaymentMode.UPI) {
                        OutlinedTextField(
                            value = upiTxnId,
                            onValueChange = {
                                upiTxnId = it
                                errorText = null
                            },
                            label = { Text("UPI Transaction ID *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    DatePickerField(
                        label = "Payment Date (DD/MM/YYYY)",
                        epochDay = paymentDate,
                        onDateSelected = { paymentDate = it }
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Payment Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (expiryDate < startDate) {
                        errorText = "Expiry date cannot be before start date"
                        return@Button
                    }
                    val fee = feeText.toDoubleOrNull()
                    if (fee == null || fee <= 0.0) {
                        errorText = "Enter a valid membership fee"
                        return@Button
                    }
                    val discount = if (discountText.isBlank()) {
                        0.0
                    } else {
                        discountText.toDoubleOrNull()
                    }
                    if (discount == null || discount < 0.0) {
                        errorText = "Discount amount cannot be negative"
                        return@Button
                    }
                    if (discount > fee) {
                        errorText = "Discount cannot exceed total membership fee"
                        return@Button
                    }
                    val netPayableFee = MembershipEntity.calculateFinalPayableAmount(
                        totalFee = fee,
                        discountAmount = discount
                    )
                    val paid = if (collectPaymentNow) (paidText.toDoubleOrNull() ?: 0.0) else 0.0
                    if (collectPaymentNow && paid < 0.0) {
                        errorText = "Paid amount cannot be negative"
                        return@Button
                    }
                    if (collectPaymentNow && paid > 0.0 && mode == PaymentMode.UPI && upiTxnId.isBlank()) {
                        errorText = "Enter UPI Transaction ID for UPI payment"
                        return@Button
                    }
                    onConfirmRenewal(
                        planLabel,
                        startDate,
                        expiryDate,
                        netPayableFee,
                        discount,
                        paid,
                        mode,
                        paymentDate,
                        upiTxnId.trim(),
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("confirm_renew_button")
            ) {
                Text("Renew Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@Composable
fun LedgerProtectionDialog(
    studentName: String,
    paymentCount: Int,
    totalPaid: Double,
    onArchiveInstead: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var acknowledged by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Protected payment history",
                tint = GoldDeep
            )
        },
        title = {
            Text(
                text = "Delete Student? Payments Preserved",
                style = MaterialTheme.typography.headlineSmall,
                color = NavyPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$studentName has $paymentCount recorded payment(s) totaling ${CurrencyUtils.formatInr(totalPaid)}. " +
                        "Deleting this student removes their profile, while ALL historical payment records are preserved safely and marked as Deleted Student.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NavyPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it },
                        modifier = Modifier.testTag("confirm_permanent_delete_checkbox")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "I understand the student profile will be removed while payment history stays preserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyPrimary
                    )
                }
                if (acknowledged) {
                    OutlinedButton(
                        onClick = onConfirmPermanentDelete,
                        border = BorderStroke(1.dp, ExpiredCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_permanent_delete_button")
                    ) {
                        Text(
                            text = "Delete Student (Keep Payments)",
                            color = ExpiredCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onArchiveInstead,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Archive Instead")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@Composable
fun ConfirmDeleteStudentDialog(
    studentName: String,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Confirm deletion",
                tint = ExpiredCrimson
            )
        },
        title = {
            Text("Delete Student?", color = NavyPrimary)
        },
        text = {
            Text(
                text = "Permanently remove $studentName from the library database? This student has no payment records.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = ExpiredCrimson),
                modifier = Modifier.testTag("confirm_delete_student_button")
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@Composable
fun ProtectedVoidPaymentDialog(
    amount: Double,
    dateText: String,
    modeLabel: String,
    upiTxnId: String,
    onConfirmVoid: () -> Unit,
    onDismiss: () -> Unit
) {
    var acknowledged by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Protected ledger entry",
                tint = ExpiredCrimson
            )
        },
        title = {
            Text("Protected Payment Entry", color = NavyPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Amount: ${CurrencyUtils.formatInr(amount)}\nDate: $dateText\nMode: $modeLabel" +
                        if (upiTxnId.isNotBlank()) "\nUPI Ref: $upiTxnId" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = NavyPrimary
                )
                Text(
                    text = "Payment records are locked against accidental deletion. Only void this entry if it was entered in error.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "I confirm I want to permanently void this payment entry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyPrimary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmVoid,
                enabled = acknowledged,
                colors = ButtonDefaults.buttonColors(containerColor = ExpiredCrimson)
            ) {
                Text("Void Entry")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Keep Record", color = NavyPrimary)
            }
        }
    )
}

@Composable
fun ConfirmRestoreBackupDialog(
    preview: BackupPreview,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Restore Backup?", color = NavyPrimary)
        },
        text = {
            Text(
                text = "Backup dated: ${preview.exportedDateText}\n" +
                    "• Students: ${preview.studentCount}\n" +
                    "• Memberships: ${preview.membershipCount}\n" +
                    "• Payments: ${preview.paymentCount}\n\n" +
                    "Restoring will replace current local records with this backup.",
                style = MaterialTheme.typography.bodyMedium,
                color = NavyPrimary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Restore Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}
