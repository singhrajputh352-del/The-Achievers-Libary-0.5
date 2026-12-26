package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PaymentEntity
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.repository.PaymentMutationResult
import com.example.data.repository.PinOperationResult
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.ExpiredCrimsonContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.TextMuted
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.PinSecurityUtils
import kotlinx.coroutines.launch

enum class HiddenPaymentAdminMode {
    NONE,
    CHANGE,
    DELETE
}

@Composable
fun HiddenPaymentAdminBar(
    activeMode: HiddenPaymentAdminMode,
    onChangePaymentClick: () -> Unit,
    onDeletePaymentClick: () -> Unit,
    onHideClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NavyContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.2.dp, GoldAccent),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hidden_payment_admin_panel")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = "Owner payment controls",
                        tint = NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Owner Payment Controls",
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onHideClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hidden_admin_hide_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = "Hide admin options",
                        tint = TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hide", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onChangePaymentClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeMode == HiddenPaymentAdminMode.CHANGE) GoldDeep else NavyPrimary
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("hidden_change_payment_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Payment", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onDeletePaymentClick,
                    border = BorderStroke(1.2.dp, ExpiredCrimson),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("hidden_delete_payment_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = ExpiredCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Delete Payment",
                        color = ExpiredCrimson,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            val helperText = when (activeMode) {
                HiddenPaymentAdminMode.CHANGE -> "Select a payment record below to edit. Security PIN will be required."
                HiddenPaymentAdminMode.DELETE -> "Select a payment record below to delete. Security PIN will be required."
                HiddenPaymentAdminMode.NONE -> "Every change or deletion requires your 6-digit Security PIN and is recorded in the Activity Log."
            }
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
fun PaymentSecurityPinSetupDialog(
    onSetupPin: suspend (pin: String, confirmPin: String) -> PinOperationResult,
    onSuccess: (createdPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 460.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Create Security PIN",
                tint = GoldDeep
            )
        },
        title = {
            Text(
                text = "Set Up Payment Security PIN",
                style = MaterialTheme.typography.headlineSmall,
                color = NavyPrimary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Create a 6-digit PIN to protect payment edits and deletions. It is stored securely as a salted hash and will never be displayed again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        if (raw.length <= PinSecurityUtils.PIN_LENGTH && raw.all { it.isDigit() }) {
                            pin = raw
                            errorText = null
                        }
                    },
                    label = { Text("New 6-digit Security PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        if (raw.length <= PinSecurityUtils.PIN_LENGTH && raw.all { it.isDigit() }) {
                            confirmPin = raw
                            errorText = null
                        }
                    },
                    label = { Text("Confirm 6-digit Security PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_confirm_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson,
                        modifier = Modifier.testTag("pin_setup_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    if (!PinSecurityUtils.isValidPinFormat(pin)) {
                        errorText = "Enter a 6-digit numeric PIN."
                        return@Button
                    }
                    if (pin != confirmPin) {
                        errorText = "PIN entries do not match."
                        return@Button
                    }
                    isBusy = true
                    scope.launch {
                        when (val result = onSetupPin(pin, confirmPin)) {
                            is PinOperationResult.Success -> {
                                val created = pin
                                pin = ""
                                confirmPin = ""
                                onSuccess(created)
                            }
                            is PinOperationResult.Error -> {
                                errorText = result.message
                                isBusy = false
                            }
                            is PinOperationResult.Locked -> {
                                errorText = "PIN entry locked for ${result.remainingSeconds}s."
                                isBusy = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("pin_setup_submit_button")
            ) {
                Text(if (isBusy) "Saving..." else "Create PIN")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@Composable
fun PaymentSecurityPinVerifyDialog(
    title: String,
    subtitle: String,
    onVerifyPin: suspend (pin: String) -> PinOperationResult,
    onVerified: (verifiedPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 460.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Verify Security PIN",
                tint = NavyPrimary
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = NavyPrimary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        if (raw.length <= PinSecurityUtils.PIN_LENGTH && raw.all { it.isDigit() }) {
                            pin = raw
                            errorText = null
                        }
                    },
                    label = { Text("Enter 6-digit Security PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_verify_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson,
                        modifier = Modifier.testTag("pin_verify_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    if (!PinSecurityUtils.isValidPinFormat(pin)) {
                        errorText = "Enter your 6-digit Security PIN."
                        return@Button
                    }
                    isBusy = true
                    scope.launch {
                        when (val result = onVerifyPin(pin)) {
                            is PinOperationResult.Success -> {
                                val verified = pin
                                pin = ""
                                onVerified(verified)
                            }
                            is PinOperationResult.Error -> {
                                errorText = result.message
                                pin = ""
                                isBusy = false
                            }
                            is PinOperationResult.Locked -> {
                                errorText = "Too many wrong attempts. Try again in ${result.remainingSeconds}s."
                                pin = ""
                                isBusy = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("pin_verify_submit_button")
            ) {
                Text(if (isBusy) "Verifying..." else "Verify PIN")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@Composable
fun ChangeSecurityPinDialog(
    onChangePin: suspend (currentPin: String, newPin: String, confirmPin: String) -> PinOperationResult,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 460.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Change Security PIN",
                tint = GoldDeep
            )
        },
        title = {
            Text("Change Security PIN", style = MaterialTheme.typography.headlineSmall, color = NavyPrimary)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Verify your current 6-digit PIN before setting a new PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { raw ->
                        if (raw.length <= PinSecurityUtils.PIN_LENGTH && raw.all { it.isDigit() }) {
                            currentPin = raw
                            errorText = null
                        }
                    },
                    label = { Text("Current 6-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_change_current_input")
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { raw ->
                        if (raw.length <= PinSecurityUtils.PIN_LENGTH && raw.all { it.isDigit() }) {
                            newPin = raw
                            errorText = null
                        }
                    },
                    label = { Text("New 6-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_change_new_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        if (raw.length <= PinSecurityUtils.PIN_LENGTH && raw.all { it.isDigit() }) {
                            confirmPin = raw
                            errorText = null
                        }
                    },
                    label = { Text("Confirm New 6-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_change_confirm_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson,
                        modifier = Modifier.testTag("pin_change_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    isBusy = true
                    scope.launch {
                        when (val result = onChangePin(currentPin, newPin, confirmPin)) {
                            is PinOperationResult.Success -> {
                                currentPin = ""
                                newPin = ""
                                confirmPin = ""
                                onSuccess()
                            }
                            is PinOperationResult.Error -> {
                                errorText = result.message
                                isBusy = false
                            }
                            is PinOperationResult.Locked -> {
                                errorText = "Too many failed attempts. Locked for ${result.remainingSeconds}s."
                                isBusy = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("pin_change_submit_button")
            ) {
                Text(if (isBusy) "Updating..." else "Update PIN")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditPaymentDialog(
    payment: PaymentEntity,
    displayStudentName: String,
    displayRegNo: String,
    isDeletedStudent: Boolean,
    verifiedPin: String,
    onSave: suspend (
        securityPin: String,
        paymentId: Long,
        amount: Double,
        mode: PaymentMode,
        category: PaymentCategory,
        paymentEpochDay: Long,
        upiTxnId: String,
        note: String
    ) -> PaymentMutationResult,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var amountText by remember(payment) { mutableStateOf(CurrencyUtils.formatInrInput(payment.amount)) }
    var mode by remember(payment) { mutableStateOf(payment.paymentMode) }
    var category by remember(payment) { mutableStateOf(payment.paymentCategory) }
    var paymentDate by remember(payment) { mutableStateOf(payment.paymentEpochDay) }
    var upiTxnId by remember(payment) { mutableStateOf(payment.upiTransactionId) }
    var note by remember(payment) { mutableStateOf(payment.note) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Change Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NavyPrimary
                )
                Text(
                    text = "$displayStudentName • Reg $displayRegNo",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (isDeletedStudent) {
                    Spacer(modifier = Modifier.height(2.dp))
                    DeletedStudentBadge()
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Original Recorded Entry",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = "${CurrencyUtils.formatInr(payment.amount)} • ${payment.paymentMode.label} • ${payment.paymentCategory.label} • ${DateUtils.formatDdMmYyyy(payment.paymentEpochDay)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = NavyPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text("Updated Amount (₹) *") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_payment_amount_input")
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
                            modifier = Modifier.testTag("edit_payment_mode_${item.name.lowercase()}")
                        ) {
                            Text(item.label)
                        }
                    }
                }

                Text("Payment Type", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PaymentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                errorText = null
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldLightContainer,
                                selectedLabelColor = NavyPrimary
                            ),
                            modifier = Modifier.testTag("edit_payment_category_${cat.name.lowercase()}")
                        )
                    }
                }

                DatePickerField(
                    label = "Payment Date (DD/MM/YYYY)",
                    epochDay = paymentDate,
                    onDateSelected = { paymentDate = it },
                    testTag = "edit_payment_date_field"
                )

                if (mode == PaymentMode.UPI) {
                    OutlinedTextField(
                        value = upiTxnId,
                        onValueChange = {
                            upiTxnId = it
                            errorText = null
                        },
                        label = { Text("Transaction Reference (UPI ID) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_payment_upi_input")
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        errorText = null
                    },
                    label = { Text("Payment Note") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_payment_note_input")
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson,
                        modifier = Modifier.testTag("edit_payment_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorText = "Enter a valid payment amount greater than ₹0."
                        return@Button
                    }
                    isBusy = true
                    scope.launch {
                        when (
                            val result = onSave(
                                verifiedPin,
                                payment.id,
                                amt,
                                mode,
                                category,
                                paymentDate,
                                upiTxnId,
                                note
                            )
                        ) {
                            is PaymentMutationResult.Success -> onSuccess()
                            is PaymentMutationResult.AuthFailed -> {
                                errorText = result.message
                                isBusy = false
                            }
                            is PaymentMutationResult.ValidationError -> {
                                errorText = result.message
                                isBusy = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("save_edited_payment_button")
            ) {
                Text(if (isBusy) "Saving..." else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

@Composable
fun ConfirmDeletePaymentDialog(
    payment: PaymentEntity,
    displayStudentName: String,
    displayRegNo: String,
    isDeletedStudent: Boolean,
    verifiedPin: String,
    onConfirmDelete: suspend (securityPin: String, paymentId: Long, reason: String) -> PaymentMutationResult,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .widthIn(max = 480.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete payment confirmation",
                tint = ExpiredCrimson
            )
        },
        title = {
            Text(
                text = "Delete Payment?",
                style = MaterialTheme.typography.headlineSmall,
                color = NavyPrimary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = ExpiredCrimsonContainer,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ExpiredCrimson.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "$displayStudentName • Reg $displayRegNo",
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (isDeletedStudent) {
                            DeletedStudentBadge()
                        }
                        HorizontalDivider(color = OutlineSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "Amount: ${CurrencyUtils.formatInr(payment.amount)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = ExpiredCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mode: ${payment.paymentMode.label} • Type: ${payment.paymentCategory.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyPrimary
                        )
                        Text(
                            text = "Date: ${DateUtils.formatDdMmYyyy(payment.paymentEpochDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyPrimary
                        )
                        if (payment.upiTransactionId.isNotBlank()) {
                            Text(
                                text = "Ref: ${payment.upiTransactionId}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = NavyPrimary
                            )
                        }
                    }
                }
                Text(
                    text = "Deleting this payment will recalculate all totals, outstanding dues, and reports. A permanent record will remain in the Payment Activity Log.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for Deletion (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_payment_reason_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpiredCrimson,
                        modifier = Modifier.testTag("delete_payment_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    isBusy = true
                    scope.launch {
                        when (val result = onConfirmDelete(verifiedPin, payment.id, reason)) {
                            is PaymentMutationResult.Success -> onSuccess()
                            is PaymentMutationResult.AuthFailed -> {
                                errorText = result.message
                                isBusy = false
                            }
                            is PaymentMutationResult.ValidationError -> {
                                errorText = result.message
                                isBusy = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExpiredCrimson),
                modifier = Modifier.testTag("confirm_delete_payment_button")
            ) {
                Text(if (isBusy) "Deleting..." else "Delete Payment")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}
