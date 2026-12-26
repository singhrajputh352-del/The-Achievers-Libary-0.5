package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.LibraryInfoEntity
import com.example.data.model.BackupPreview
import com.example.data.repository.PinOperationResult
import com.example.ui.components.ChangeSecurityPinDialog
import com.example.ui.components.ConfirmRestoreBackupDialog
import com.example.ui.components.PaymentSecurityPinSetupDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    libraryInfo: LibraryInfoEntity,
    isSecurityPinConfigured: Boolean,
    onSaveLibraryInfo: (LibraryInfoEntity) -> Unit,
    onSetupSecurityPin: suspend (pin: String, confirmPin: String) -> PinOperationResult,
    onChangeSecurityPin: suspend (currentPin: String, newPin: String, confirmPin: String) -> PinOperationResult,
    onOpenAuditLog: () -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onParseBackupPreview: (String) -> Result<BackupPreview>,
    onConfirmRestoreBackup: (String) -> Unit,
    onGenerateStudentsCsv: suspend () -> String,
    onGeneratePaymentsCsv: suspend () -> String,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var libraryName by remember(libraryInfo) { mutableStateOf(libraryInfo.libraryName) }
    var ownerName by remember(libraryInfo) { mutableStateOf(libraryInfo.ownerName) }
    var phone by remember(libraryInfo) { mutableStateOf(libraryInfo.phone) }
    var address by remember(libraryInfo) { mutableStateOf(libraryInfo.address) }
    var totalSeatsText by remember(libraryInfo) { mutableStateOf(libraryInfo.totalSeats.toString()) }
    var upiId by remember(libraryInfo) { mutableStateOf(libraryInfo.upiId) }

    var morningPriceText by remember(libraryInfo) {
        mutableStateOf(CurrencyUtils.formatPriceInput(libraryInfo.morningShiftPrice))
    }
    var noonPriceText by remember(libraryInfo) {
        mutableStateOf(CurrencyUtils.formatPriceInput(libraryInfo.noonShiftPrice))
    }
    var afternoonPriceText by remember(libraryInfo) {
        mutableStateOf(CurrencyUtils.formatPriceInput(libraryInfo.afternoonShiftPrice))
    }
    var eveningPriceText by remember(libraryInfo) {
        mutableStateOf(CurrencyUtils.formatPriceInput(libraryInfo.eveningShiftPrice))
    }
    var fullDayPriceText by remember(libraryInfo) {
        mutableStateOf(CurrencyUtils.formatPriceInput(libraryInfo.fullDayShiftPrice))
    }
    var pricingError by remember { mutableStateOf<String?>(null) }

    var pendingRestorePreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }

    LaunchedEffect(libraryInfo) {
        libraryName = libraryInfo.libraryName
        ownerName = libraryInfo.ownerName
        phone = libraryInfo.phone
        address = libraryInfo.address
        totalSeatsText = libraryInfo.totalSeats.toString()
        upiId = libraryInfo.upiId
        morningPriceText = CurrencyUtils.formatPriceInput(libraryInfo.morningShiftPrice)
        noonPriceText = CurrencyUtils.formatPriceInput(libraryInfo.noonShiftPrice)
        afternoonPriceText = CurrencyUtils.formatPriceInput(libraryInfo.afternoonShiftPrice)
        eveningPriceText = CurrencyUtils.formatPriceInput(libraryInfo.eveningShiftPrice)
        fullDayPriceText = CurrencyUtils.formatPriceInput(libraryInfo.fullDayShiftPrice)
        pricingError = null
    }

    fun writeTextToUri(uri: Uri, content: String, successMsg: String) {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open output stream")
                }
            }.onSuccess {
                onNotifyMessage(successMsg)
            }.onFailure { err ->
                onNotifyMessage("Export failed: ${err.localizedMessage ?: "Write error"}")
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onGenerateBackupJson()
                writeTextToUri(uri, json, "Backup saved successfully")
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readResult = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Unable to read selected file")
                    }
                }
                readResult.onSuccess { text ->
                    onParseBackupPreview(text)
                        .onSuccess { preview -> pendingRestorePreview = preview }
                        .onFailure { err ->
                            onNotifyMessage(err.localizedMessage ?: "Invalid backup file")
                        }
                }.onFailure { err ->
                    onNotifyMessage("Could not open file: ${err.localizedMessage}")
                }
            }
        }
    }

    val exportStudentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onGenerateStudentsCsv()
                writeTextToUri(uri, csv, "Student records exported to CSV")
            }
        }
    }

    val exportPaymentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onGeneratePaymentsCsv()
                writeTextToUri(uri, csv, "Payment records exported to CSV")
            }
        }
    }

    val fileDate = DateUtils.formatCompactFileDate(DateUtils.todayEpochDay())

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .testTag("settings_lazy_column")
    ) {
        item {
            Column {
                Text(
                    text = "Settings & Data",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NavyPrimary
                )
                Text(
                    text = "Offline backups, CSV exports & library details",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        item {
            SectionHeader(
                title = "Payment Security & Activity Log",
                subtitle = "Protect payment edits/deletions with a 6-digit PIN"
            )
        }

        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = if (isSecurityPinConfigured) {
                            "A 6-digit Payment Security PIN is active. Changing the PIN requires verifying your current PIN."
                        } else {
                            "No Payment Security PIN is set yet. Create one before editing or deleting any payment record."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Button(
                        onClick = {
                            if (isSecurityPinConfigured) {
                                showChangePinDialog = true
                            } else {
                                showPinSetupDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_security_pin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSecurityPinConfigured) "Change Security PIN" else "Set Up Security PIN",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAuditLog,
                        border = BorderStroke(1.dp, GoldAccent),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_open_audit_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = GoldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Payment Activity Log", color = NavyPrimary)
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Backup & Restore",
                subtitle = "Full offline JSON snapshot of all records"
            )
        }

        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Keep a safe copy of your students, memberships, payments, and library settings on your device or drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                backupLauncher.launch("archivers_library_backup_$fileDate.json")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup")
                        }

                        OutlinedButton(
                            onClick = {
                                restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            border = BorderStroke(1.dp, GoldAccent),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("restore_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = null,
                                tint = GoldDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore", color = NavyPrimary)
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Export Records",
                subtitle = "Spreadsheet-ready CSV reports"
            )
        }

        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            exportStudentsLauncher.launch("archivers_students_$fileDate.csv")
                        },
                        border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.35f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("export_students_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableChart,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Student Records (.csv)", color = NavyPrimary)
                    }

                    OutlinedButton(
                        onClick = {
                            exportPaymentsLauncher.launch("archivers_payments_$fileDate.csv")
                        },
                        border = BorderStroke(1.dp, GoldAccent),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("export_payments_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            tint = GoldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Payment Records (.csv)", color = NavyPrimary)
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Library Information",
                subtitle = "Saved offline for receipts & shift pricing"
            )
        }

        item {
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
                    OutlinedTextField(
                        value = libraryName,
                        onValueChange = { libraryName = it },
                        label = { Text("Library Name") },
                        singleLine = true,
                        colors = settingsFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_library_name")
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Owner Name") },
                        singleLine = true,
                        colors = settingsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Library Contact Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = settingsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Library Address") },
                        maxLines = 2,
                        colors = settingsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = totalSeatsText,
                            onValueChange = { totalSeatsText = it },
                            label = { Text("Total Seats") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = settingsFieldColors(),
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            label = { Text("Library UPI ID (Reference)") },
                            singleLine = true,
                            colors = settingsFieldColors(),
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    HorizontalDivider(color = OutlineSubtle, modifier = Modifier.padding(vertical = 4.dp))

                    Surface(
                        color = CreamElevated,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = GoldDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Shift-wise Membership Pricing (₹)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Configure monthly rates per shift for new admissions & renewals. Existing students' saved fees and payments remain unchanged.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )

                            ShiftPriceField(
                                label = "Morning Shift Price (₹)",
                                value = morningPriceText,
                                onValueChange = {
                                    morningPriceText = it
                                    pricingError = null
                                },
                                testTag = "settings_price_morning"
                            )
                            ShiftPriceField(
                                label = "Noon Shift Price (₹)",
                                value = noonPriceText,
                                onValueChange = {
                                    noonPriceText = it
                                    pricingError = null
                                },
                                testTag = "settings_price_noon"
                            )
                            ShiftPriceField(
                                label = "Afternoon Shift Price (₹)",
                                value = afternoonPriceText,
                                onValueChange = {
                                    afternoonPriceText = it
                                    pricingError = null
                                },
                                testTag = "settings_price_afternoon"
                            )
                            ShiftPriceField(
                                label = "Evening Shift Price (₹)",
                                value = eveningPriceText,
                                onValueChange = {
                                    eveningPriceText = it
                                    pricingError = null
                                },
                                testTag = "settings_price_evening"
                            )
                            ShiftPriceField(
                                label = "Full Day Shift Price (₹)",
                                value = fullDayPriceText,
                                onValueChange = {
                                    fullDayPriceText = it
                                    pricingError = null
                                },
                                testTag = "settings_price_full_day"
                            )

                            if (pricingError != null) {
                                Text(
                                    text = pricingError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpiredCrimson,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("settings_pricing_error")
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val morning = parseShiftPrice(morningPriceText)
                            val noon = parseShiftPrice(noonPriceText)
                            val afternoon = parseShiftPrice(afternoonPriceText)
                            val evening = parseShiftPrice(eveningPriceText)
                            val fullDay = parseShiftPrice(fullDayPriceText)

                            val invalidLabel = when {
                                morning == null -> "Morning Shift Price"
                                noon == null -> "Noon Shift Price"
                                afternoon == null -> "Afternoon Shift Price"
                                evening == null -> "Evening Shift Price"
                                fullDay == null -> "Full Day Shift Price"
                                else -> null
                            }
                            if (invalidLabel != null) {
                                pricingError = "Enter a valid non-negative price (₹0 or more) for $invalidLabel."
                                return@Button
                            }

                            onSaveLibraryInfo(
                                LibraryInfoEntity(
                                    id = 1,
                                    libraryName = libraryName.trim().ifBlank { "The Archivers Library" },
                                    ownerName = ownerName.trim(),
                                    phone = phone.trim(),
                                    address = address.trim(),
                                    totalSeats = totalSeatsText.toIntOrNull()?.coerceAtLeast(1) ?: 50,
                                    defaultMonthlyFee = 0.0,
                                    upiId = upiId.trim(),
                                    morningShiftPrice = morning!!,
                                    noonShiftPrice = noon!!,
                                    afternoonShiftPrice = afternoon!!,
                                    eveningShiftPrice = evening!!,
                                    fullDayShiftPrice = fullDay!!
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_library_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Library Information", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (pendingRestorePreview != null) {
        val preview = pendingRestorePreview!!
        ConfirmRestoreBackupDialog(
            preview = preview,
            onConfirmRestore = {
                onConfirmRestoreBackup(preview.jsonContent)
                pendingRestorePreview = null
            },
            onDismiss = { pendingRestorePreview = null }
        )
    }

    if (showPinSetupDialog) {
        PaymentSecurityPinSetupDialog(
            onSetupPin = onSetupSecurityPin,
            onSuccess = { showPinSetupDialog = false },
            onDismiss = { showPinSetupDialog = false }
        )
    }

    if (showChangePinDialog) {
        ChangeSecurityPinDialog(
            onChangePin = onChangeSecurityPin,
            onSuccess = { showChangePinDialog = false },
            onDismiss = { showChangePinDialog = false }
        )
    }
}

@Composable
private fun ShiftPriceField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = { Text("₹ ") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        colors = settingsFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

private fun parseShiftPrice(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return 0.0
    val parsed = trimmed.toDoubleOrNull() ?: return null
    return if (parsed < 0.0 || parsed.isNaN() || parsed.isInfinite()) null else parsed
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NavyPrimary,
    unfocusedBorderColor = OutlineWarm,
    focusedContainerColor = SurfaceWhite,
    unfocusedContainerColor = SurfaceWhite
)
