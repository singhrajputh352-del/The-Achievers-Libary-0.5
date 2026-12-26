package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LibraryInfoEntity
import com.example.data.model.DashboardStats
import com.example.data.model.StudentSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatarMonogram
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.ExpiringAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.StudentFilter
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    libraryInfo: LibraryInfoEntity,
    stats: DashboardStats,
    onAddStudentClick: () -> Unit,
    onNavigateStudentsWithFilter: (StudentFilter) -> Unit,
    onNavigateReports: () -> Unit,
    onStudentClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayText = DateUtils.formatDdMmYyyy(DateUtils.todayEpochDay())

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        item {
            HeroLibraryHeader(
                libraryName = libraryInfo.libraryName.ifBlank { "The Archivers Library" },
                todayText = todayText,
                occupiedSeats = stats.totalStudents,
                totalSeats = libraryInfo.totalSeats,
                onAddStudentClick = onAddStudentClick
            )
        }

        item {
            SectionHeader(
                title = "Daily Overview",
                subtitle = "Live offline ledger as of $todayText"
            )
        }

        item {
            DashboardKpiGrid(
                stats = stats,
                onNavigateStudentsWithFilter = onNavigateStudentsWithFilter,
                onNavigateReports = onNavigateReports
            )
        }

        if (stats.totalStudents == 0 && stats.archivedStudents == 0) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.PersonAdd,
                    title = "Welcome to ${libraryInfo.libraryName.ifBlank { "The Archivers Library" }}",
                    description = "Your offline library register is ready. Add your first student to start tracking seats, memberships, and UPI or cash fees.",
                    actionLabel = "Add First Student",
                    onActionClick = onAddStudentClick
                )
            }
        } else {
            item {
                SectionHeader(
                    title = "Expiring Today & Soon",
                    subtitle = "Memberships expiring within 5 days",
                    actionText = "View All",
                    onActionClick = { onNavigateStudentsWithFilter(StudentFilter.EXPIRING_SOON) }
                )
            }

            if (stats.expiringTodayAndSoonList.isEmpty()) {
                item {
                    OutlinedCard(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No memberships expiring today or in the next 5 days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(stats.expiringTodayAndSoonList.take(5), key = { "exp_${it.student.id}" }) { summary ->
                    DashboardStudentRow(
                        summary = summary,
                        highlightText = summary.currentMembership?.let {
                            "Expires ${DateUtils.formatDdMmYyyy(it.membership.expiryEpochDay)}"
                        } ?: "",
                        onClick = { onStudentClick(summary.student.id) }
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Pending Dues",
                    subtitle = "Students with unpaid membership balances",
                    actionText = "See Dues",
                    onActionClick = { onNavigateStudentsWithFilter(StudentFilter.PENDING_DUES) }
                )
            }

            if (stats.outstandingDueList.isEmpty()) {
                item {
                    OutlinedCard(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.outlinedCardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "All active student fees are settled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ActiveGreen,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(stats.outstandingDueList.take(5), key = { "due_${it.student.id}" }) { summary ->
                    DashboardStudentRow(
                        summary = summary,
                        highlightText = "Due: ${CurrencyUtils.formatInr(summary.totalDue)}",
                        highlightColor = ExpiredCrimson,
                        onClick = { onStudentClick(summary.student.id) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun HeroLibraryHeader(
    libraryName: String,
    todayText: String,
    occupiedSeats: Int,
    totalSeats: Int,
    onAddStudentClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_library_banner),
                contentDescription = stringResource(R.string.cd_library_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                NavyDeep.copy(alpha = 0.65f),
                                NavyPrimary.copy(alpha = 0.90f),
                                NavyDeep.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = todayText,
                            color = GoldLightContainer,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Seats: $occupiedSeats / $totalSeats",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = libraryName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Private Study Hall & Fee Register",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldLightContainer.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onAddStudentClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = NavyDeep
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_add_student_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Student",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiGrid(
    stats: DashboardStats,
    onNavigateStudentsWithFilter: (StudentFilter) -> Unit,
    onNavigateReports: () -> Unit
) {
    val items = listOf(
        Triple(
            "Total Students",
            stats.totalStudents.toString(),
            Triple(Icons.Outlined.Groups, NavyPrimary, "${stats.archivedStudents} archived")
        ) to { onNavigateStudentsWithFilter(StudentFilter.ACTIVE_ROSTER) },
        Triple(
            "Active Plans",
            stats.activeMemberships.toString(),
            Triple(Icons.Outlined.VerifiedUser, ActiveGreen, "Currently valid")
        ) to { onNavigateStudentsWithFilter(StudentFilter.ACTIVE_ROSTER) },
        Triple(
            "Expired",
            stats.expiredMemberships.toString(),
            Triple(Icons.Outlined.EventBusy, ExpiredCrimson, "Needs renewal")
        ) to { onNavigateStudentsWithFilter(StudentFilter.EXPIRED) },
        Triple(
            "Expiring Today",
            stats.expiringTodayCount.toString(),
            Triple(Icons.Outlined.Today, ExpiringAmber, "Action today")
        ) to { onNavigateStudentsWithFilter(StudentFilter.EXPIRING_SOON) },
        Triple(
            "Total Due",
            CurrencyUtils.formatInr(stats.totalDueAmount),
            Triple(Icons.Outlined.AccountBalanceWallet, ExpiredCrimson, "Pending balance")
        ) to { onNavigateStudentsWithFilter(StudentFilter.PENDING_DUES) },
        Triple(
            "Today's Collection",
            CurrencyUtils.formatInr(stats.todaysCollection),
            Triple(
                Icons.Outlined.CurrencyRupee,
                GoldDeep,
                "UPI ${CurrencyUtils.formatInr(stats.todaysUpiCollection)} • Cash ${CurrencyUtils.formatInr(stats.todaysCashCollection)}"
            )
        ) to onNavigateReports
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2
        val rows = items.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { (data, onClick) ->
                        val (title, value, meta) = data
                        val (icon, color, sub) = meta
                        MetricKpiCard(
                            title = title,
                            value = value,
                            icon = icon,
                            accentColor = color,
                            subtitle = sub,
                            onClick = onClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size < columns) {
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStudentRow(
    summary: StudentSummary,
    highlightText: String,
    highlightColor: Color = TextMuted,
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
            StudentAvatarMonogram(name = summary.student.fullName)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.student.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Seat ${summary.student.seatNumber} • ${summary.student.shiftDisplayLabel} • Reg ${summary.student.registrationNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (highlightText.isNotBlank()) {
                    Text(
                        text = highlightText,
                        style = MaterialTheme.typography.labelMedium,
                        color = highlightColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                status = summary.status,
                daysRemaining = summary.daysRemaining
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open student profile",
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
