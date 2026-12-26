package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PaymentAuditLogEntity
import com.example.data.model.PaymentAuditAction
import com.example.ui.components.AuditActionBadge
import com.example.ui.components.DeletedStudentBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerShieldNotice
import com.example.ui.components.PaymentCategoryBadge
import com.example.ui.components.PaymentModeBadge
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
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
fun PaymentAuditLogScreen(
    auditLogs: List<PaymentAuditLogEntity>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var actionFilter by remember { mutableStateOf<PaymentAuditAction?>(null) }

    val filteredLogs = remember(auditLogs, actionFilter) {
        if (actionFilter == null) {
            auditLogs
        } else {
            auditLogs.filter { it.action == actionFilter }
        }
    }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Payment Activity Log",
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
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("payment_audit_log_list")
        ) {
            item {
                LedgerShieldNotice(
                    text = "Immutable log: records cannot be edited or deleted. Every payment creation, change, and deletion is permanently preserved."
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = actionFilter == null,
                        onClick = { actionFilter = null },
                        label = { Text("All (${auditLogs.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = GoldLightContainer
                        ),
                        modifier = Modifier.testTag("audit_filter_all")
                    )
                    FilterChip(
                        selected = actionFilter == PaymentAuditAction.CREATED,
                        onClick = { actionFilter = PaymentAuditAction.CREATED },
                        label = { Text("Created") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ActiveGreen,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("audit_filter_created")
                    )
                    FilterChip(
                        selected = actionFilter == PaymentAuditAction.CHANGED,
                        onClick = { actionFilter = PaymentAuditAction.CHANGED },
                        label = { Text("Changed") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldDeep,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("audit_filter_changed")
                    )
                    FilterChip(
                        selected = actionFilter == PaymentAuditAction.DELETED,
                        onClick = { actionFilter = PaymentAuditAction.DELETED },
                        label = { Text("Deleted") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ExpiredCrimson,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("audit_filter_deleted")
                    )
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No activity log entries",
                        description = "Recorded, edited, and deleted payment events will appear here permanently with full timestamps and amounts."
                    )
                }
            } else {
                items(filteredLogs, key = { "audit_${it.id}" }) { log ->
                    PaymentAuditLogCard(log = log)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentAuditLogCard(log: PaymentAuditLogEntity) {
    val borderColor = when (log.action) {
        PaymentAuditAction.CREATED -> OutlineWarm
        PaymentAuditAction.CHANGED -> GoldDeep.copy(alpha = 0.45f)
        PaymentAuditAction.DELETED -> ExpiredCrimson.copy(alpha = 0.45f)
    }

    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_log_row_${log.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                AuditActionBadge(action = log.action)
                Text(
                    text = DateUtils.formatDateTimeDdMmYyyyHhMm(log.timestampMillis),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = log.studentName.ifBlank { "Unknown Student" },
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Reg No.: ${log.registrationNumber.ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextMuted
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentModeBadge(mode = log.paymentMode)
                PaymentCategoryBadge(category = log.paymentCategory)
                if (log.isDeletedStudent) {
                    DeletedStudentBadge()
                }
            }

            Surface(
                color = CreamElevated,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, OutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(
                            text = "Original Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = CurrencyUtils.formatInr(log.originalAmount),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (log.action == PaymentAuditAction.DELETED) ExpiredCrimson else NavyPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (log.updatedAmount != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Updated Amount",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = CurrencyUtils.formatInr(log.updatedAmount),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = GoldDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (log.modificationDetails.isNotBlank()) {
                HorizontalDivider(color = OutlineSubtle)
                Text(
                    text = log.modificationDetails,
                    style = MaterialTheme.typography.bodySmall,
                    color = NavyPrimary
                )
            }
        }
    }
}
