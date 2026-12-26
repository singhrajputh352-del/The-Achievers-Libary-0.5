package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LibraryInfoEntity
import com.example.data.local.PaymentEntity
import com.example.data.model.MembershipWithPayments
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.StudentSummary
import com.example.data.repository.PaymentMutationResult
import com.example.data.repository.PinOperationResult
import com.example.ui.components.ConfirmDeletePaymentDialog
import com.example.ui.components.ConfirmDeleteStudentDialog
import com.example.ui.components.EditPaymentDialog
import com.example.ui.components.HiddenPaymentAdminBar
import com.example.ui.components.HiddenPaymentAdminMode
import com.example.ui.components.LedgerShieldNotice
import com.example.ui.components.PaymentCategoryBadge
import com.example.ui.components.PaymentModeBadge
import com.example.ui.components.PaymentSecurityPinSetupDialog
import com.example.ui.components.PaymentSecurityPinVerifyDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.RenewMembershipDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatarMonogram
import com.example.ui.theme.ActiveGreen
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    summary: StudentSummary?,
    libraryInfo: LibraryInfoEntity,
    onBack: () -> Unit,
    onEditStudent: (Long) -> Unit,
    onToggleArchive: (Long, String, Boolean) -> Unit,
    onDeleteStudentRequest: (Long, String) -> Unit,
    onRecordPayment: (
        studentId: Long,
        membershipId: Long,
        amount: Double,
        mode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        note: String
    ) -> Unit,
    onRenewMembership: (
        studentId: Long,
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
    ) -> Unit,
    isSecurityPinConfigured: Boolean,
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
    var paymentTargetMembership by remember { mutableStateOf<MembershipWithPayments?>(null) }
    var showRenewDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }

    var headerTapCount by remember { mutableIntStateOf(0) }
    var adminOptionsRevealed by remember { mutableStateOf(false) }
    var adminMode by remember { mutableStateOf(HiddenPaymentAdminMode.NONE) }
    var pendingActionType by remember { mutableStateOf(HiddenPaymentAdminMode.NONE) }
    var pendingPaymentTarget by remember { mutableStateOf<PaymentEntity?>(null) }
    var verifiedPinForAction by remember { mutableStateOf<String?>(null) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPinVerifyDialog by remember { mutableStateOf(false) }
    var paymentToEdit by remember { mutableStateOf<PaymentEntity?>(null) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    fun resetAdminControls() {
        headerTapCount = 0
        adminOptionsRevealed = false
        adminMode = HiddenPaymentAdminMode.NONE
        pendingActionType = HiddenPaymentAdminMode.NONE
        pendingPaymentTarget = null
        verifiedPinForAction = null
        showPinSetupDialog = false
        showPinVerifyDialog = false
        paymentToEdit = null
        paymentToDelete = null
    }

    fun startProtectedPaymentAction(action: HiddenPaymentAdminMode, payment: PaymentEntity) {
        pendingActionType = action
        pendingPaymentTarget = payment
        if (isSecurityPinConfigured) {
            showPinVerifyDialog = true
        } else {
            showPinSetupDialog = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { resetAdminControls() }
    }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Student Profile",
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
                actions = {
                    if (summary != null) {
                        IconButton(
                            onClick = { onEditStudent(summary.student.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.action_edit_student),
                                tint = NavyPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                onToggleArchive(
                                    summary.student.id,
                                    summary.student.fullName,
                                    !summary.student.isArchived
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("archive_student_button")
                        ) {
                            Icon(
                                imageVector = if (summary.student.isArchived) {
                                    Icons.Outlined.Unarchive
                                } else {
                                    Icons.Outlined.Archive
                                },
                                contentDescription = if (summary.student.isArchived) {
                                    stringResource(R.string.action_unarchive_student)
                                } else {
                                    stringResource(R.string.action_archive_student)
                                },
                                tint = GoldDeep
                            )
                        }
                        IconButton(
                            onClick = { showConfirmDeleteDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete_student),
                                tint = ExpiredCrimson
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamBackground)
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (summary == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Text("Student record not found.", color = TextMuted)
            }
            return@Scaffold
        }

        val student = summary.student
        val current = summary.currentMembership
        val membershipMap = remember(summary.membershipHistory) {
            summary.membershipHistory.associateBy { it.membership.id }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("student_detail_lazy_column")
        ) {
            item {
                OutlinedCard(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, OutlineWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StudentAvatarMonogram(
                                name = student.fullName,
                                isArchived = student.isArchived
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = NavyPrimary
                                )
                                if (student.isArchived) {
                                    Text(
                                        text = "Archived Student",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldDeep
                                    )
                                }
                            }
                            StatusPill(
                                status = summary.status,
                                daysRemaining = summary.daysRemaining
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = OutlineSubtle)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            InfoChipItem(
                                icon = Icons.Outlined.Phone,
                                label = "Mobile",
                                value = student.mobileNumber,
                                modifier = Modifier.weight(1f)
                            )
                            InfoChipItem(
                                icon = Icons.Outlined.Badge,
                                label = "Reg No.",
                                value = student.registrationNumber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            InfoChipItem(
                                icon = Icons.Outlined.EventSeat,
                                label = "Seat",
                                value = student.seatNumber,
                                modifier = Modifier.weight(1f)
                            )
                            InfoChipItem(
                                icon = Icons.Outlined.Schedule,
                                label = "Shift Time",
                                value = student.shiftDisplayLabel,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (student.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Notes: ${student.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = OutlineSubtle)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { onEditStudent(student.id) },
                                border = BorderStroke(1.dp, OutlineWarm),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = NavyPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit", color = NavyPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    onToggleArchive(student.id, student.fullName, !student.isArchived)
                                },
                                border = BorderStroke(1.dp, OutlineWarm),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (student.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = null,
                                    tint = GoldDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (student.isArchived) "Restore" else "Archive",
                                    color = NavyPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { showConfirmDeleteDialog = true },
                                border = BorderStroke(1.dp, ExpiredCrimson.copy(alpha = 0.55f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_delete_student_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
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

            item {
                SectionHeader(
                    title = "Current Membership",
                    subtitle = "Fee summary & countdown"
                )
            }

            item {
                if (current != null) {
                    CurrentMembershipCard(
                        membership = current,
                        totalOutstandingAcrossAll = summary.totalDue,
                        onRecordPaymentClick = {
                            val target = summary.membershipHistory.firstOrNull { it.dueAmount > 0.0 } ?: current
                            paymentTargetMembership = target
                        },
                        onRenewClick = { showRenewDialog = true }
                    )
                } else {
                    OutlinedCard(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "No membership plan assigned yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { showRenewDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Assign Membership")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Membership History",
                    subtitle = "${summary.membershipHistory.size} recorded plan(s)"
                )
            }

            if (summary.membershipHistory.isEmpty()) {
                item {
                    Text(
                        text = "No past memberships recorded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            } else {
                items(summary.membershipHistory, key = { "mem_${it.membership.id}" }) { item ->
                    MembershipHistoryRow(
                        item = item,
                        onPayDue = { paymentTargetMembership = item }
                    )
                }
            }

            item {
                val tapInteraction = remember { MutableInteractionSource() }
                SectionHeader(
                    title = "Payment History",
                    subtitle = "${summary.allPayments.size} transaction(s) • Total paid ${CurrencyUtils.formatInr(summary.totalPaid)}",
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
                        .testTag("student_payment_history_heading")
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
                LedgerShieldNotice(
                    text = "Deleting a student never deletes their payment history. All records are preserved permanently in the financial ledger."
                )
            }

            if (summary.allPayments.isEmpty()) {
                item {
                    OutlinedCard(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No payments recorded for this student yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(summary.allPayments, key = { "pay_${it.id}" }) { payment ->
                    val linkedMembership = membershipMap[payment.membershipId]
                    val periodLabel = linkedMembership?.let {
                        "${DateUtils.formatDdMmYyyy(it.membership.startEpochDay)} – ${DateUtils.formatDdMmYyyy(it.membership.expiryEpochDay)}"
                    } ?: payment.membershipPeriodSnapshot.ifBlank { "-" }
                    PaymentHistoryRow(
                        payment = payment,
                        studentName = student.fullName,
                        registrationNumber = student.registrationNumber,
                        membershipPeriod = periodLabel,
                        showAdminActions = adminOptionsRevealed,
                        adminMode = adminMode,
                        onRowTap = {
                            when (adminMode) {
                                HiddenPaymentAdminMode.CHANGE -> startProtectedPaymentAction(HiddenPaymentAdminMode.CHANGE, payment)
                                HiddenPaymentAdminMode.DELETE -> startProtectedPaymentAction(HiddenPaymentAdminMode.DELETE, payment)
                                HiddenPaymentAdminMode.NONE -> Unit
                            }
                        },
                        onChangeClick = {
                            startProtectedPaymentAction(HiddenPaymentAdminMode.CHANGE, payment)
                        },
                        onDeleteClick = {
                            startProtectedPaymentAction(HiddenPaymentAdminMode.DELETE, payment)
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (paymentTargetMembership != null && summary != null) {
        val target = paymentTargetMembership!!
        RecordPaymentDialog(
            studentName = summary.student.fullName,
            membership = target,
            onDismiss = { paymentTargetMembership = null },
            onConfirmPayment = { amount, mode, date, txnId, note ->
                onRecordPayment(
                    summary.student.id,
                    target.membership.id,
                    amount,
                    mode,
                    date,
                    txnId,
                    note
                )
                paymentTargetMembership = null
            }
        )
    }

    if (showRenewDialog && summary != null) {
        val today = DateUtils.todayEpochDay()
        val suggestedStart = summary.currentMembership?.let {
            maxOf(today, it.membership.expiryEpochDay + 1L)
        } ?: today
        RenewMembershipDialog(
            studentName = summary.student.fullName,
            studentShifts = summary.student.shiftTimes,
            suggestedStartEpochDay = suggestedStart,
            libraryInfo = libraryInfo,
            onDismiss = { showRenewDialog = false },
            onConfirmRenewal = { plan, start, expiry, fee, discount, paid, mode, payDate, txnId, note ->
                onRenewMembership(
                    summary.student.id,
                    plan,
                    start,
                    expiry,
                    fee,
                    discount,
                    paid,
                    mode,
                    payDate,
                    txnId,
                    note
                )
                showRenewDialog = false
            }
        )
    }

    if (showConfirmDeleteDialog && summary != null) {
        ConfirmDeleteStudentDialog(
            studentName = summary.student.fullName,
            onConfirmDelete = {
                showConfirmDeleteDialog = false
                onDeleteStudentRequest(summary.student.id, summary.student.fullName)
            },
            onDismiss = { showConfirmDeleteDialog = false }
        )
    }

    if (showPinSetupDialog) {
        PaymentSecurityPinSetupDialog(
            onSetupPin = onSetupSecurityPin,
            onSuccess = { createdPin ->
                showPinSetupDialog = false
                val target = pendingPaymentTarget
                val action = pendingActionType
                if (target != null && action != HiddenPaymentAdminMode.NONE) {
                    verifiedPinForAction = createdPin
                    if (action == HiddenPaymentAdminMode.CHANGE) {
                        paymentToEdit = target
                    } else if (action == HiddenPaymentAdminMode.DELETE) {
                        paymentToDelete = target
                    }
                }
                pendingPaymentTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                showPinSetupDialog = false
                pendingPaymentTarget = null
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
                val target = pendingPaymentTarget
                val action = pendingActionType
                if (target != null && action != HiddenPaymentAdminMode.NONE) {
                    verifiedPinForAction = verifiedPin
                    if (action == HiddenPaymentAdminMode.CHANGE) {
                        paymentToEdit = target
                    } else if (action == HiddenPaymentAdminMode.DELETE) {
                        paymentToDelete = target
                    }
                }
                pendingPaymentTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                showPinVerifyDialog = false
                pendingPaymentTarget = null
                pendingActionType = HiddenPaymentAdminMode.NONE
            }
        )
    }

    if (paymentToEdit != null && verifiedPinForAction != null && summary != null) {
        val p = paymentToEdit!!
        val pin = verifiedPinForAction!!
        EditPaymentDialog(
            payment = p,
            displayStudentName = p.studentName.ifBlank { summary.student.fullName },
            displayRegNo = p.registrationNumber.ifBlank { summary.student.registrationNumber },
            isDeletedStudent = p.isDeletedStudent,
            verifiedPin = pin,
            onSave = onUpdatePaymentAuthorized,
            onSuccess = {
                paymentToEdit = null
                verifiedPinForAction = null
                adminMode = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                paymentToEdit = null
                verifiedPinForAction = null
            }
        )
    }

    if (paymentToDelete != null && verifiedPinForAction != null && summary != null) {
        val p = paymentToDelete!!
        val pin = verifiedPinForAction!!
        ConfirmDeletePaymentDialog(
            payment = p,
            displayStudentName = p.studentName.ifBlank { summary.student.fullName },
            displayRegNo = p.registrationNumber.ifBlank { summary.student.registrationNumber },
            isDeletedStudent = p.isDeletedStudent,
            verifiedPin = pin,
            onConfirmDelete = onDeletePaymentAuthorized,
            onSuccess = {
                paymentToDelete = null
                verifiedPinForAction = null
                adminMode = HiddenPaymentAdminMode.NONE
            },
            onDismiss = {
                paymentToDelete = null
                verifiedPinForAction = null
            }
        )
    }
}

@Composable
private fun InfoChipItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = GoldDeep,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = NavyPrimary
        )
    }
}

@Composable
private fun CurrentMembershipCard(
    membership: MembershipWithPayments,
    totalOutstandingAcrossAll: Double,
    onRecordPaymentClick: () -> Unit,
    onRenewClick: () -> Unit
) {
    val fee = membership.membership.totalFee.coerceAtLeast(1.0)
    val progress = (membership.paidAmount / fee).toFloat().coerceIn(0f, 1f)

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("current_membership_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = GoldLightContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = membership.membership.planLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldDeep,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                StatusPill(
                    status = membership.status,
                    daysRemaining = membership.daysRemaining
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Start Date", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = DateUtils.formatDdMmYyyy(membership.membership.startEpochDay),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = NavyPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Expiry Date", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = DateUtils.formatDdMmYyyy(membership.membership.expiryEpochDay),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = NavyPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = if (membership.dueAmount <= 0.0) ActiveGreen else GoldAccent,
                trackColor = CreamElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (membership.membership.discountAmount > 0.0) {
                Surface(
                    color = CreamElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, OutlineWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text("Total Fee", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = CurrencyUtils.formatInr(membership.membership.originalTotalFee),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = NavyPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Discount", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "- ${CurrencyUtils.formatInr(membership.membership.discountAmount)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = GoldDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Final Payable", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = CurrencyUtils.formatInr(membership.membership.finalPayableFee),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = NavyPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (membership.membership.discountAmount > 0.0) "Final Payable" else "Total Fee",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = CurrencyUtils.formatInr(membership.membership.totalFee),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = NavyPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = CurrencyUtils.formatInr(membership.paidAmount),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = ActiveGreen
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Due Amount", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = CurrencyUtils.formatInr(totalOutstandingAcrossAll),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (totalOutstandingAcrossAll > 0.0) ExpiredCrimson else ActiveGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRecordPaymentClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("record_payment_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Payment")
                }

                OutlinedButton(
                    onClick = onRenewClick,
                    border = BorderStroke(1.dp, GoldAccent),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("renew_membership_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Autorenew,
                        contentDescription = null,
                        tint = GoldDeep,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Renew Plan", color = NavyPrimary)
                }
            }
        }
    }
}

@Composable
private fun MembershipHistoryRow(
    item: MembershipWithPayments,
    onPayDue: () -> Unit
) {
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
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.membership.planLabel} • ${DateUtils.formatDdMmYyyy(item.membership.startEpochDay)} → ${DateUtils.formatDdMmYyyy(item.membership.expiryEpochDay)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (item.membership.discountAmount > 0.0) {
                        "Total ${CurrencyUtils.formatInr(item.membership.originalTotalFee)} • Disc ${CurrencyUtils.formatInr(item.membership.discountAmount)} • Payable ${CurrencyUtils.formatInr(item.membership.totalFee)} • Paid ${CurrencyUtils.formatInr(item.paidAmount)} • Due ${CurrencyUtils.formatInr(item.dueAmount)}"
                    } else {
                        "Fee ${CurrencyUtils.formatInr(item.membership.totalFee)} • Paid ${CurrencyUtils.formatInr(item.paidAmount)} • Due ${CurrencyUtils.formatInr(item.dueAmount)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            if (item.dueAmount > 0.0) {
                OutlinedButton(
                    onClick = onPayDue,
                    border = BorderStroke(1.dp, ExpiredCrimson),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Pay Due", color = ExpiredCrimson, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                StatusPill(status = item.status, daysRemaining = item.daysRemaining)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentHistoryRow(
    payment: PaymentEntity,
    studentName: String,
    registrationNumber: String,
    membershipPeriod: String,
    showAdminActions: Boolean,
    adminMode: HiddenPaymentAdminMode,
    onRowTap: () -> Unit,
    onChangeClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val displayName = payment.studentName.ifBlank { studentName }
    val displayReg = payment.registrationNumber.ifBlank { registrationNumber }
    val rowBorder = when {
        showAdminActions && adminMode == HiddenPaymentAdminMode.DELETE -> ExpiredCrimson.copy(alpha = 0.55f)
        showAdminActions && adminMode == HiddenPaymentAdminMode.CHANGE -> GoldAccent
        else -> OutlineWarm
    }
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (showAdminActions && adminMode != HiddenPaymentAdminMode.NONE) {
                    Modifier.clickable(onClick = onRowTap)
                } else {
                    Modifier
                }
            )
            .testTag("payment_history_row_${payment.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = CurrencyUtils.formatInr(payment.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
                PaymentCategoryBadge(category = payment.paymentCategory)
                PaymentModeBadge(mode = payment.paymentMode)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$displayName • Reg $displayReg",
                style = MaterialTheme.typography.bodySmall,
                color = NavyPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Date: ${DateUtils.formatDdMmYyyy(payment.paymentEpochDay)} • Plan: $membershipPeriod",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            if (payment.upiTransactionId.isNotBlank()) {
                Text(
                    text = "UPI Txn ID: ${payment.upiTransactionId}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = NavyPrimary
                )
            }
            if (payment.note.isNotBlank()) {
                Text(
                    text = "Note: ${payment.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            if (showAdminActions) {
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
                            .testTag("row_change_payment_${payment.id}")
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
                            .testTag("row_delete_payment_${payment.id}")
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
