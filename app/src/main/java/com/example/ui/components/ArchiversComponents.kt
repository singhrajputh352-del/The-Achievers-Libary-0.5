package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MembershipStatus
import com.example.data.model.PaymentAuditAction
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.ActiveGreenContainer
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.ExpiredCrimsonContainer
import com.example.ui.theme.ExpiringAmber
import com.example.ui.theme.ExpiringAmberContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.UpiTeal
import com.example.ui.theme.UpiTealContainer
import com.example.util.DateUtils

@Composable
fun StatusPill(
    status: MembershipStatus,
    daysRemaining: Long?,
    modifier: Modifier = Modifier
) {
    val (bg, fg, text) = when (status) {
        MembershipStatus.ACTIVE -> Triple(
            ActiveGreenContainer,
            ActiveGreen,
            if (daysRemaining != null) "${daysRemaining}d left" else "Active"
        )
        MembershipStatus.EXPIRING_SOON -> Triple(
            ExpiringAmberContainer,
            ExpiringAmber,
            when (daysRemaining) {
                0L -> "Expires Today"
                1L -> "1d left"
                null -> "Expiring Soon"
                else -> "${daysRemaining}d left"
            }
        )
        MembershipStatus.EXPIRED -> Triple(
            ExpiredCrimsonContainer,
            ExpiredCrimson,
            if (daysRemaining != null && daysRemaining < 0L) {
                "Expired ${-daysRemaining}d ago"
            } else {
                "Expired"
            }
        )
        MembershipStatus.NONE -> Triple(
            CreamElevated,
            TextMuted,
            "No Plan"
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun PaymentModeBadge(
    mode: PaymentMode,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (mode) {
        PaymentMode.UPI -> Triple(UpiTealContainer, UpiTeal, Icons.Rounded.QrCode2)
        PaymentMode.CASH -> Triple(CashEmeraldContainer, CashEmerald, Icons.Rounded.Payments)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = mode.label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = mode.label,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PaymentCategoryBadge(
    category: PaymentCategory,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border, icon) = when (category) {
        PaymentCategory.RENEWAL -> Quadruple(
            GoldLightContainer,
            GoldDeep,
            GoldAccent.copy(alpha = 0.65f),
            Icons.Rounded.Autorenew
        )
        PaymentCategory.DUES_CLEARANCE -> Quadruple(
            NavyContainer,
            NavyPrimary,
            NavyPrimary.copy(alpha = 0.30f),
            Icons.Rounded.AccountBalanceWallet
        )
        PaymentCategory.NEW_MEMBERSHIP -> Quadruple(
            ActiveGreenContainer,
            ActiveGreen,
            ActiveGreen.copy(alpha = 0.30f),
            Icons.Rounded.PersonAdd
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, border),
        modifier = modifier.testTag("payment_category_badge_${category.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = category.label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = category.label,
                color = fg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DeletedStudentBadge(
    modifier: Modifier = Modifier
) {
    Surface(
        color = ExpiredCrimsonContainer,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, ExpiredCrimson.copy(alpha = 0.35f)),
        modifier = modifier.testTag("deleted_student_badge")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOff,
                contentDescription = "Deleted student",
                tint = ExpiredCrimson,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Deleted Student",
                color = ExpiredCrimson,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AuditActionBadge(
    action: PaymentAuditAction,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border, icon) = when (action) {
        PaymentAuditAction.CREATED -> Quadruple(
            ActiveGreenContainer,
            ActiveGreen,
            ActiveGreen.copy(alpha = 0.35f),
            Icons.Rounded.AddCircleOutline
        )
        PaymentAuditAction.CHANGED -> Quadruple(
            GoldLightContainer,
            GoldDeep,
            GoldAccent.copy(alpha = 0.65f),
            Icons.Rounded.EditNote
        )
        PaymentAuditAction.DELETED -> Quadruple(
            ExpiredCrimsonContainer,
            ExpiredCrimson,
            ExpiredCrimson.copy(alpha = 0.40f),
            Icons.Rounded.DeleteOutline
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, border),
        modifier = modifier.testTag("audit_action_badge_${action.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = action.label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = action.label,
                color = fg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
fun StudentAvatarMonogram(
    name: String,
    isArchived: Boolean = false,
    modifier: Modifier = Modifier
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "A" }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (isArchived) CreamElevated else NavyPrimary)
            .border(1.5.dp, if (isArchived) OutlineWarm else GoldAccent, CircleShape)
    ) {
        Text(
            text = initials,
            color = if (isArchived) TextMuted else GoldLightContainer,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).then(titleModifier)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = NavyPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
        if (actionText != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = actionText,
                    color = GoldDeep,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun MetricKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = NavyPrimary,
    containerTint: Color = SurfaceWhite,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = containerTint),
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = cardModifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = NavyPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    epochDay: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "date_picker_field"
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = DateUtils.formatDdMmYyyy(epochDay),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        trailingIcon = {
            IconButton(
                onClick = { showDialog = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${testTag}_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = stringResource(R.string.cd_pick_date),
                    tint = GoldDeep
                )
            }
        },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NavyPrimary,
            unfocusedBorderColor = OutlineWarm,
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite
        ),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .testTag(testTag)
    )

    if (showDialog) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.toPickerMillis(epochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(DateUtils.fromPickerMillis(millis))
                        }
                        showDialog = false
                    }
                ) {
                    Text("Select", color = NavyPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(GoldLightContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = GoldDeep,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onActionClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun LedgerShieldNotice(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NavyContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.16f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.cd_ledger_protected),
                tint = NavyPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = NavyPrimary
            )
        }
    }
}
