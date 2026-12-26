package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StudentSummary
import com.example.ui.components.ConfirmDeleteStudentDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatarMonogram
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.ActiveGreenContainer
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.ExpiredCrimsonContainer
import com.example.ui.theme.GoldAccent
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
fun StudentsScreen(
    students: List<StudentSummary>,
    searchQuery: String,
    activeFilter: StudentFilter,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (StudentFilter) -> Unit,
    onAddStudentClick: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onEditStudent: (Long) -> Unit,
    onToggleArchive: (Long, String, Boolean) -> Unit,
    onDeleteStudentRequest: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteStudent by remember { mutableStateOf<Pair<Long, String>?>(null) }

    Scaffold(
        containerColor = CreamBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddStudentClick,
                containerColor = NavyPrimary,
                contentColor = GoldLightContainer,
                modifier = Modifier.testTag("fab_add_student")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = stringResource(R.string.action_add_student)
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Student Directory",
                style = MaterialTheme.typography.headlineMedium,
                color = NavyPrimary
            )
            Text(
                text = "Search by name, mobile, registration or seat",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search name, mobile, reg #, seat...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search students",
                        tint = NavyPrimary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite,
                    focusedBorderColor = NavyPrimary,
                    unfocusedBorderColor = OutlineWarm
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                StudentFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = GoldLightContainer,
                            containerColor = SurfaceWhite,
                            labelColor = NavyPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = activeFilter == filter,
                            borderColor = OutlineWarm
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (students.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                EmptyStateCard(
                    icon = Icons.Rounded.School,
                    title = if (searchQuery.isNotBlank()) "No matching students" else "No students in ${activeFilter.label}",
                    description = if (searchQuery.isNotBlank()) {
                        "Try searching with another name, mobile number, registration number, or seat."
                    } else if (activeFilter == StudentFilter.ACTIVE_ROSTER) {
                        "Tap the Add Student button to enroll a new member."
                    } else {
                        "No student records match this filter right now."
                    },
                    actionLabel = if (activeFilter == StudentFilter.ACTIVE_ROSTER && searchQuery.isBlank()) "Add Student" else null,
                    onActionClick = if (activeFilter == StudentFilter.ACTIVE_ROSTER && searchQuery.isBlank()) onAddStudentClick else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(students, key = { it.student.id }) { summary ->
                        StudentDirectoryCard(
                            summary = summary,
                            onClick = { onStudentClick(summary.student.id) },
                            onEditClick = { onEditStudent(summary.student.id) },
                            onToggleArchiveClick = {
                                onToggleArchive(
                                    summary.student.id,
                                    summary.student.fullName,
                                    !summary.student.isArchived
                                )
                            },
                            onDeleteClick = {
                                pendingDeleteStudent = summary.student.id to summary.student.fullName
                            }
                        )
                    }
                }
            }
        }
    }

    if (pendingDeleteStudent != null) {
        val (targetId, targetName) = pendingDeleteStudent!!
        ConfirmDeleteStudentDialog(
            studentName = targetName,
            onConfirmDelete = {
                pendingDeleteStudent = null
                onDeleteStudentRequest(targetId, targetName)
            },
            onDismiss = { pendingDeleteStudent = null }
        )
    }
}

@Composable
private fun StudentDirectoryCard(
    summary: StudentSummary,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleArchiveClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val student = summary.student
    val current = summary.currentMembership
    var menuExpanded by remember { mutableStateOf(false) }

    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (student.isArchived) CreamElevated else SurfaceWhite
        ),
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("student_card_${student.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                StudentAvatarMonogram(
                    name = student.fullName,
                    isArchived = student.isArchived
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = student.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (student.isArchived) {
                            Surface(
                                color = OutlineWarm,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Archived",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = "Mobile",
                                tint = TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = student.mobileNumber,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = TextMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.EventSeat,
                                contentDescription = "Seat",
                                tint = GoldAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Seat ${student.seatNumber} • ${student.shiftDisplayLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NavyPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    status = summary.status,
                    daysRemaining = summary.daysRemaining
                )
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("student_menu_${student.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Student options for ${student.fullName}",
                            tint = TextMuted
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Student") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = NavyPrimary)
                            },
                            onClick = {
                                menuExpanded = false
                                onEditClick()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(if (student.isArchived) "Restore Student" else "Archive Student")
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (student.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = null,
                                    tint = NavyPrimary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleArchiveClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Student", color = ExpiredCrimson, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = ExpiredCrimson)
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            },
                            modifier = Modifier.testTag("menu_delete_student_${student.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (current != null) {
                        "Reg: ${student.registrationNumber} • ${DateUtils.formatDdMmYyyy(current.membership.startEpochDay)} → ${DateUtils.formatDdMmYyyy(current.membership.expiryEpochDay)}"
                    } else {
                        "Reg: ${student.registrationNumber} • No active plan"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (summary.totalDue > 0.0) {
                    Surface(
                        color = ExpiredCrimsonContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Due ${CurrencyUtils.formatInr(summary.totalDue)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = ExpiredCrimson,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (current != null) {
                    Surface(
                        color = ActiveGreenContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Paid",
                            style = MaterialTheme.typography.labelSmall,
                            color = ActiveGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
