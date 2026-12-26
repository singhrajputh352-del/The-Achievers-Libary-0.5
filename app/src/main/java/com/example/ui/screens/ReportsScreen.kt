package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyBarPoint
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentRecordDetail
import com.example.data.model.ReportSnapshot
import com.example.data.model.StudentSummary
import com.example.data.repository.PaymentMutationResult
import com.example.data.repository.PinOperationResult
import com.example.ui.components.ConfirmDeletePaymentDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.DeletedStudentBadge
import com.example.ui.components.EditPaymentDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HiddenPaymentAdminBar
import com.example.ui.components.HiddenPaymentAdminMode
import com.example.ui.components.PaymentCategoryBadge
import com.example.ui.components.PaymentModeBadge
import com.example.ui.components.PaymentSecurityPinSetupDialog
import com.example.ui.components.PaymentSecurityPinVerifyDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudentAvatarMonogram
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.ExpiredCrimsonContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.UpiTeal
import com.example.ui.theme.UpiTealContainer
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@Composable
fun ReportsScreen(
    snapshot: ReportSnapshot,
    allPayments: List<PaymentRecordDetail>,
    isSecurityPinConfigured: Boolean,
    onSelectDate: (Long) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onStudentClick: (Long) -> Unit,
    onDeletedStudentPaymentClick: () -> Unit,
    onOpenAuditLog: () -> Unit,
    onSetupSecurityPin: suspend (pin: String, confirmPin: String) -> PinOperationResult,
    onVerifySecurityPin: suspend (pin: String) -> PinOperationResult,
    onUpdatePaymentAuthorized: suspend (
        securityPin: String,
        paymentId: Long,
        amount: Double,
        mode: PaymentMode,
        category: PaymentCategory,
        paymentEpochDay: Long,
        upiTxnId: String,
        note: String
    ) -> PaymentMutationResult,
    onDeletePaymentAuthorized: suspend (
        securityPin: String,
        paymentId: Long,
        reason: String
    ) -> PaymentMutationResult,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Collections", "UPI & Cash", "Dues")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Financial Reports",
                style = MaterialTheme.typography.headlineMedium,
                color = NavyPrimary
            )
            Text(
                text = "Daily, monthly, mode-wise collections & outstanding dues",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CreamBackground,
            contentColor = NavyPrimary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = GoldAccent
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("report_tab_${index}")
                )
            }
        }

        when (selectedTab) {
            0 -> CollectionsReportTab(
                snapshot = snapshot,
                onSelectDate = onSelectDate,
                onShiftMonth = onShiftMonth,
                onStudentClick = onStudentClick,
                onDeletedStudentPaymentClick = onDeletedStudentPaymentClick
            )
            1 -> PaymentModesReportTab(
                snapshot = snapshot,
                allPayments = allPayments,
                isSecurityPinConfigured = isSecurityPinConfigured,
                onStudentClick = onStudentClick,
                onDeletedStudentPaymentClick = onDeletedStudentPaymentClick,
                onOpenAuditLog = onOpenAuditLog,
                onSetupSecurityPin = onSetupSecurityPin,
                onVerifySecurityPin = onVerifySecurityPin,
                onUpdatePaymentAuthorized = onUpdatePaymentAuthorized,
                onDeletePaymentAuthorized = onDeletePaymentAuthorized
            )
            2 -> OutstandingDuesTab(
                snapshot = snapshot,
                onStudentClick = onStudentClick
            )
        }
    }
}

@Composable
private fun CollectionsReportTab(
    snapshot: ReportSnapshot,
    onSelectDate: (Long) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onStudentClick: (Long) -> Unit,
    onDeletedStudentPaymentClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Daily Collection",
                subtitle = "Collections for ${DateUtils.formatDdMmYyyy(snapshot.selectedDateEpochDay)}"
            )
        }

        item {
            DatePickerField(
                label = "Report Date (DD/MM/YYYY)",
                epochDay = snapshot.selectedDateEpochDay,
                onDateSelected = onSelectDate,
                testTag = "report_daily_date_field"
            )
        }

        item {
            CollectionSummaryCard(
                title = "Total on ${DateUtils.formatDdMmYyyy(snapshot.selectedDateEpochDay)}",
                totalAmount = snapshot.dailyTotal,
                upiAmount = snapshot.dailyUpi,
                cashAmount = snapshot.dailyCash,
                countLabel = "${snapshot.dailyPayments.size} transaction(s)"
            )
        }

        if (snapshot.dailyPayments.isNotEmpty()) {
            items(snapshot.dailyPayments, key = { "daily_${it.payment.id}" }) { detail ->
                PaymentLedgerRow(
                    detail = detail,
                    onClick = {
                        val sid = detail.payment.studentId
                        if (detail.isDeletedStudent || sid == null) {
                            onDeletedStudentPaymentClick()
                        } else {
                            onStudentClick(sid)
                        }
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = "Monthly Collection",
                subtitle = "Daily breakdown across the month"
            )
        }

        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = { onShiftMonth(-1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("report_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = NavyPrimary
                        )
                    }
                    Text(
                        text = DateUtils.formatMonthYear(snapshot.selectedYear, snapshot.selectedMonth),
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("report_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = NavyPrimary
                        )
                    }
                }
            }
        }

        item {
            CollectionSummaryCard(
                title = DateUtils.formatMonthYear(snapshot.selectedYear, snapshot.selectedMonth),
                totalAmount = snapshot.monthlyTotal,
                upiAmount = snapshot.monthlyUpi,
                cashAmount = snapshot.monthlyCash,
                countLabel = "${snapshot.monthlyPaymentCount} transaction(s)"
            )
        }

        item {
            MonthlyBarChartCard(bars = snapshot.monthlyDailyBars)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentModesReportTab(
    snapshot: ReportSnapshot,
    allPayments: List<PaymentRecordDetail>,
    isSecurityPinConfigured: Boolean,
    onStudentClick: (Long) -> Unit,
    onDeletedStudentPaymentClick: () -> Unit,
    onOpenAuditLog: () -> Unit,
    onSetupSecurityPin: suspend (pin: String, confirmPin: String) -> PinOperationResult,
    onVerifySecurityPin: suspend (pin: String) -> PinOperationResult,
    onUpdatePaymentAuthorized: suspend (
        securityPin: String,
        paymentId: Long,
        amount: Double,
        mode: PaymentMode,
        category: PaymentCategory,
        paymentEpochDay: Long,
        upiTxnId: String,
        note: String
    ) -> PaymentMutationResult,
    onDeletePaymentAuthorized: suspend (
        securityPin: String,
        paymentId: Long,
        reason: String
    ) -> PaymentMutationResult
) {
    var modeFilter by remember { mutableStateOf<PaymentMode?>(null) }
    var categoryFilter by remember { mutableStateOf<PaymentCategory?>(null) }

    var headerTapCount by remember { mutableIntStateOf(0) }
    var adminOptionsRevealed by remember { mutableStateOf(false) }
    var adminMode by remember { mutableStateOf(HiddenPaymentAdminMode.NONE) }
    var pendingActionType by remember { mutableStateOf(HiddenPaymentAdminMode.NONE) }
    var pendingDetailTarget by remember { mutableStateOf<PaymentRecordDetail?>(null) }
    var verifiedPinForAction by remember { mutableStateOf<String?>(null) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPinVerifyDialog by remember { mutableStateOf(false) }
    var detailToEdit by remember { mutableStateOf<PaymentRecordDetail?>(null) }
    var detailToDelete by remember { mutableStateOf<PaymentRecordDetail?>(null) }

    fun resetAdminControls() {
        headerTapCount = 0
        adminOptionsRevealed = false
        adminMode = HiddenPaymentAdminMode.NONE
        pendingActionType = HiddenPaymentAdminMode.NONE
        pendingDetailTarget = null
        verifiedPinForAction = null
        showPinSetupDialog = false
        showPinVerifyDialog = false
        detailToEdit = null
        detailToDelete = null
    }

    fun startProtectedAction(action: HiddenPaymentAdminMode, detail: PaymentRecordDetail) {
        pendingActionType = action
        pendingDetailTarget = detail
        if (isSecurityPinConfigured) {
            showPinVerifyDialog = true
        } else {
            showPinSetupDialog = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { resetAdminControls() }
    }

    val visiblePayments = remember(allPayments, modeFilter, categoryFilter) {
        allPayments.filter { detail ->
            (modeFilter == null || detail.payment.paymentMode == modeFilter) &&
                (categoryFilter == null || detail.payment.paymentCategory == categoryFilter)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("reports_payment_history_list")
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ModeTotalsCard(
                    title = "UPI Collection",
                    amount = snapshot.allTimeUpi,
                    containerColor = UpiTealContainer,
                    accentColor = UpiTeal,
                    icon = Icons.Rounded.QrCode2,
                    subtitle = "All recorded UPI",
                    modifier = Modifier.weight(1f)
                )
                ModeTotalsCard(
                    title = "Cash Collection",
                    amount = snapshot.allTimeCash,
                    containerColor = CashEmeraldContainer,
                    accentColor = CashEmerald,
                    icon = Icons.Rounded.Payments,
                    subtitle = "All recorded Cash",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenAuditLog,
                border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_audit_log_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = NavyPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Payment Activity Log", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            val tapInteraction = remember { MutableInteractionSource() }
            SectionHeader(
                title = "Payment History",
                subtitle = "Total collected: ${CurrencyUtils.formatInr(snapshot.allTimeTotal)}",
                titleModifier = Modifier
                    .clickable(
                        interactionSource = tapInteraction,
                        indication = null
                    ) {
                        if (!adminOptionsRevealed) {
                            headerTapCount += 1
                            if (headerTapCount >= 10) {
                                adminOptionsRevealed = true
                            }
                        }
                    }
                    .testTag("reports_payment_history_heading")
            )
        }

        if (adminOptionsRevealed) {
            item {
                HiddenPaymentAdminBar(
                    activeMode = adminMode,
                    onChangePaymentClick = {
                        adminMode = if (adminMode == HiddenPaymentAdminMode.CHANGE) {
                            HiddenPaymentAdminMode.NONE
                        } else {
                            HiddenPaymentAdminMode.CHANGE
                        }
                    },
                    onDeletePaymentClick = {
                        adminMode = if (adminMode == HiddenPaymentAdminMode.DELETE) {
                            HiddenPaymentAdminMode.NONE
                        } else {
                            HiddenPaymentAdminMode.DELETE
                        }
                    },
                    onHideClick = { resetAdminControls() }
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = modeFilter == null,
                    onClick = { modeFilter = null },
                    label = { Text("All Modes (${allPayments.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = GoldLightContainer
                    )
                )
                FilterChip(
                    selected = modeFilter == PaymentMode.UPI,
                    onClick = { modeFilter = PaymentMode.UPI },
                    label = { Text("UPI") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = UpiTeal,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = modeFilter == PaymentMode.CASH,
                    onClick = { modeFilter = PaymentMode.CASH },
                    label = { Text("Cash") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CashEmerald,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All Types") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = GoldLightContainer
                    ),
                    modifier = Modifier.testTag("filter_category_all")
                )
                FilterChip(
                    selected = categoryFilter == PaymentCategory.RENEWAL,
                    onClick = { categoryFilter = PaymentCategory.RENEWAL },
                    label = { Text("Renewal") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldLightContainer,
                        selectedLabelColor = GoldDeep
                    ),
                    modifier = Modifier.testTag("filter_category_renewal")
                )
                FilterChip(
                    selected = categoryFilter == PaymentCategory.DUES_CLEARANCE,
                    onClick = { categoryFilter = PaymentCategory.DUES_CLEARANCE },
                    label = { Text("Dues Clearance") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("filter_category_dues_clearance")
                )
                FilterChip(
                    selected = categoryFilter == PaymentCategory.NEW_MEMBERSHIP,
                    onClick = { categoryFilter = PaymentCategory.NEW_MEMBERSHIP },
                    label = { Text("New Plan") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = GoldLightContainer
                    ),
                    modifier = Modifier.testTag("filter_category_new")
                )
            }
        }

        if (visiblePayments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "No payment records match",
                    description = "Payments recorded for renewals, dues clearances, and new plans appear here with full audit details."
                )
            }
        } else {
            items(visiblePayments, key = { "ledger_${it.payment.id}" }) { detail ->
                PaymentLedgerRow(
                    detail = detail,
                    showAdminActions = adminOptionsRevealed,
                    adminMode = adminMode,
                    onClick = {
                        when (adminMode) {
                            HiddenPaymentAdminMode.CHANGE -> startProtectedAction(HiddenPaymentAdminMode.CHANGE, detail)
                            HiddenPaymentAdminMode.DELETE -> startProtectedAction(HiddenPaymentAdminMode.DELETE, detail)
                            HiddenPaymentAdminMode.NONE -> {
                                val sid = detail.payment.studentId
                                if (detail.isDeletedStudent || sid == null) {
                                    onDeletedStudentPaymentClick()
                                } else {
                                    onStudentClick(sid)
                                }
                            }
                        }
                    },
                    onChangeClick = { startProtectedAction(HiddenPaymentAdminMode.CHANGE, detail) },
                    onDeleteClick = { startProtectedAction(HiddenPaymentAdminMode.DELETE, detail) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showPinSetupDialog) {
        PaymentSecurityPinSetupDialog(
            onSetupPin = onSetupSecurityPin,
            onSuccess = { createdPin ->
                showPinSetupDialog = false
                val target = pendingDetailTarget
                val action = pendingActionType
                if (target != null && action != HiddenPaymentAdminMode.NONE) {
                    verifiedPinForAction = createdPin
                    if (action == HiddenPaymentAdminMode.CHANGE) {
                        detailToEdit = target
                    } else if (action == HiddenPaymentAdminMode.DELETE) {
                        detailToDelete = target
                    }
                }
                pendingDetailTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                showPinSetupDialog = false
                pendingDetailTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            }
        )
    }

    if (showPinVerifyDialog) {
        val actionLabel = if (pendingActionType == HiddenPaymentAdminMode.DELETE) {
            "delete this payment"
        } else {
            "change this payment"
        }
        PaymentSecurityPinVerifyDialog(
            title = "Security PIN Required",
            subtitle = "Enter your 6-digit Security PIN to $actionLabel.",
            onVerifyPin = onVerifySecurityPin,
            onVerified = { verifiedPin ->
                showPinVerifyDialog = false
                val target = pendingDetailTarget
                val action = pendingActionType
                if (target != null && action != HiddenPaymentAdminMode.NONE) {
                    verifiedPinForAction = verifiedPin
                    if (action == HiddenPaymentAdminMode.CHANGE) {
                        detailToEdit = target
                    } else if (action == HiddenPaymentAdminMode.DELETE) {
                        detailToDelete = target
                    }
                }
                pendingDetailTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                showPinVerifyDialog = false
                pendingDetailTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            }
        )
    }

    if (detailToEdit != null && verifiedPinForAction != null) {
        val d = detailToEdit!!
        val pin = verifiedPinForAction!!
        EditPaymentDialog(
            payment = d.payment,
            displayStudentName = d.studentName,
            displayRegNo = d.registrationNumber,
            isDeletedStudent = d.isDeletedStudent,
            verifiedPin = pin,
            onSave = onUpdatePaymentAuthorized,
            onSuccess = {
                detailToEdit = null
                verifiedPinForAction = null
                adminMode = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                detailToEdit = null
                verifiedPinForAction = null
            }
        )
    }

    if (detailToDelete != null && verifiedPinForAction != null) {
        val d = detailToDelete!!
        val pin = verifiedPinForAction!!
        ConfirmDeletePaymentDialog(
            payment = d.payment,
            displayStudentName = d.studentName,
            displayRegNo = d.registrationNumber,
            isDeletedStudent = d.isDeletedStudent,
            verifiedPin = pin,
            onConfirmDelete = onDeletePaymentAuthorized,
            onSuccess = {
                detailToDelete = null
                verifiedPinForAction = null
                adminMode = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                detailToDelete = null
                verifiedPinForAction = null
            }
        )
    }
}

@Composable
private fun OutstandingDuesTab(
    snapshot: ReportSnapshot,
    onStudentClick: (Long) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(containerColor = ExpiredCrimsonContainer),
                border = BorderStroke(1.dp, ExpiredCrimson.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Total Outstanding Dues",
                            style = MaterialTheme.typography.labelLarge,
                            color = ExpiredCrimson
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatInr(snapshot.totalOutstandingDue),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = ExpiredCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${snapshot.outstandingStudents.size} student(s) with pending balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = ExpiredCrimson,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        if (snapshot.outstandingStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "No outstanding dues",
                    description = "Every recorded membership fee has been fully paid."
                )
            }
        } else {
            items(snapshot.outstandingStudents, key = { "due_rep_${it.student.id}" }) { summary ->
                DueStudentReportRow(
                    summary = summary,
                    onClick = { onStudentClick(summary.student.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CollectionSummaryCard(
    title: String,
    totalAmount: Double,
    upiAmount: Double,
    cashAmount: Double,
    countLabel: String
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDeep
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = CurrencyUtils.formatInr(totalAmount),
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = NavyPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = OutlineSubtle)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("UPI Collection", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = CurrencyUtils.formatInr(upiAmount),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = UpiTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Cash Collection", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = CurrencyUtils.formatInr(cashAmount),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = CashEmerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyBarChartCard(bars: List<DailyBarPoint>) {
    val maxTotal = bars.maxOfOrNull { it.total } ?: 0.0
    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Daily Collection Trend",
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(color = NavyPrimary, label = "UPI")
                    LegendDot(color = GoldAccent, label = "Cash")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (maxTotal <= 0.0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(CreamElevated, MaterialTheme.shapes.small)
                ) {
                    Text(
                        text = "No collections recorded in this month yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    val count = bars.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.65f).coerceAtLeast(3f)
                    bars.forEachIndexed { idx, point ->
                        if (point.total > 0.0) {
                            val totalH = ((point.total / maxTotal) * size.height).toFloat()
                            val upiH = ((point.upiAmount / maxTotal) * size.height).toFloat()
                            val cashH = totalH - upiH
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f

                            if (cashH > 0f) {
                                drawRoundRect(
                                    color = GoldAccent,
                                    topLeft = Offset(left, size.height - cashH),
                                    size = Size(barWidth, cashH),
                                    cornerRadius = CornerRadius(3f, 3f)
                                )
                            }
                            if (upiH > 0f) {
                                drawRoundRect(
                                    color = NavyPrimary,
                                    topLeft = Offset(left, size.height - totalH),
                                    size = Size(barWidth, upiH),
                                    cornerRadius = CornerRadius(3f, 3f)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Day 1", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Day ${bars.size / 2}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Day ${bars.size}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(50))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun ModeTotalsCard(
    title: String,
    amount: Double,
    containerColor: Color,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = CurrencyUtils.formatInr(amount),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentLedgerRow(
    detail: PaymentRecordDetail,
    onClick: () -> Unit,
    showAdminActions: Boolean = false,
    adminMode: HiddenPaymentAdminMode = HiddenPaymentAdminMode.NONE,
    onChangeClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val rowBorder = when {
        showAdminActions && adminMode == HiddenPaymentAdminMode.DELETE -> ExpiredCrimson.copy(alpha = 0.55f)
        showAdminActions && adminMode == HiddenPaymentAdminMode.CHANGE -> GoldAccent
        detail.isDeletedStudent -> ExpiredCrimson.copy(alpha = 0.35f)
        else -> OutlineWarm
    }
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("payment_ledger_row_${detail.payment.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.studentName,
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentCategoryBadge(category = detail.payment.paymentCategory)
                        PaymentModeBadge(mode = detail.payment.paymentMode)
                        if (detail.isDeletedStudent) {
                            DeletedStudentBadge()
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Reg ${detail.registrationNumber} • Seat ${detail.seatNumber} • ${DateUtils.formatDdMmYyyy(detail.payment.paymentEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    if (detail.payment.upiTransactionId.isNotBlank()) {
                        Text(
                            text = "UPI Ref: ${detail.payment.upiTransactionId}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = UpiTeal
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = CurrencyUtils.formatInr(detail.payment.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            if (showAdminActions && onChangeClick != null && onDeleteClick != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onChangeClick,
                        border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ledger_change_payment_${detail.payment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Change payment",
                            tint = NavyPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Change", color = NavyPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onDeleteClick,
                        border = BorderStroke(1.dp, ExpiredCrimson.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ledger_delete_payment_${detail.payment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete payment",
                            tint = ExpiredCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = ExpiredCrimson, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DueStudentReportRow(
    summary: StudentSummary,
    onClick: () -> Unit
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            StudentAvatarMonogram(
                name = summary.student.fullName,
                isArchived = summary.student.isArchived
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.student.fullName + if (summary.student.isArchived) " (Archived)" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary
                )
                Text(
                    text = "Reg ${summary.student.registrationNumber} • Seat ${summary.student.seatNumber} • ${summary.student.mobileNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = "Paid ${CurrencyUtils.formatInr(summary.totalPaid)} of ${CurrencyUtils.formatInr(summary.totalFee)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyUtils.formatInr(summary.totalDue),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = ExpiredCrimson,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open profile to collect payment",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
