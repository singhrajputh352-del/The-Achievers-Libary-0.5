package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SeatBookingResult
import com.example.data.model.SeatDotColor
import com.example.data.model.SeatShiftSlot
import com.example.data.model.SeatState
import com.example.data.model.SeatUtils
import com.example.data.model.ShiftTime
import com.example.data.model.StudentSummary
import com.example.ui.components.AssignSeatStudentDialog
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.ExpiredCrimson
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SeatAvailableGrey
import com.example.ui.theme.SeatBookedYellow
import com.example.ui.theme.SeatBookedYellowContainer
import com.example.ui.theme.SeatFullDayGreen
import com.example.ui.theme.SeatFullDayGreenContainer
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextNavy
import kotlinx.coroutines.launch

private enum class SeatFilter(val label: String, val tag: String) {
    ALL("All (103)", "seat_filter_all"),
    AVAILABLE("Available", "seat_filter_available"),
    SHIFT_BOOKED("Shift Booked", "seat_filter_booked"),
    FULL_DAY("Full Day", "seat_filter_full_day")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeatsScreen(
    seats: List<SeatState>,
    students: List<StudentSummary>,
    onAssignSeatShift: suspend (seatNumber: Int, shift: ShiftTime, studentId: Long) -> SeatBookingResult,
    onReleaseSeatShift: suspend (seatNumber: Int, shift: ShiftTime) -> SeatBookingResult,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var activeFilter by remember { mutableStateOf(SeatFilter.ALL) }
    var selectedSeatNumber by remember { mutableStateOf<Int?>(null) }
    var pendingAssignShift by remember { mutableStateOf<ShiftTime?>(null) }
    var assignErrorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val totalSeats = seats.size
    val fullDayCount = remember(seats) { seats.count { it.isFullDay } }
    val partialCount = remember(seats) { seats.count { !it.isFullDay && it.hasAnyBooking } }
    val fullyAvailableCount = remember(seats) { seats.count { !it.hasAnyBooking } }

    val displayedSeats = remember(seats, activeFilter) {
        when (activeFilter) {
            SeatFilter.ALL -> seats
            SeatFilter.AVAILABLE -> seats.filter { !it.hasAnyBooking }
            SeatFilter.SHIFT_BOOKED -> seats.filter { !it.isFullDay && it.hasAnyBooking }
            SeatFilter.FULL_DAY -> seats.filter { it.isFullDay }
        }
    }

    val existingSeatSummaryByStudent = remember(seats) {
        val map = mutableMapOf<Long, MutableList<String>>()
        seats.forEach { seat ->
            seat.slots.forEach { slot ->
                val sid = slot.studentId
                if (sid != null && slot.isBooked) {
                    map.getOrPut(sid) { mutableListOf() }
                        .add("Seat ${seat.seatLabel} (${slot.shift.label})")
                }
            }
        }
        map.mapValues { it.value.joinToString(", ") }
    }

    val selectedSeat = remember(seats, selectedSeatNumber) {
        selectedSeatNumber?.let { num -> seats.firstOrNull { it.seatNumber == num } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Header bar matching existing screens
        Surface(
            color = NavyPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldLightContainer.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EventSeat,
                            contentDescription = null,
                            tint = GoldLightContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Seat Management",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite
                        )
                        Text(
                            text = "$totalSeats fixed seats (01–103) • 5 shifts per seat",
                            style = MaterialTheme.typography.bodySmall,
                            color = SurfaceWhite.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SeatSummaryPill(
                        label = "Total",
                        count = totalSeats,
                        dotColor = NavyContainer,
                        modifier = Modifier.weight(1f)
                    )
                    SeatSummaryPill(
                        label = "Free",
                        count = fullyAvailableCount,
                        dotColor = SeatAvailableGrey,
                        modifier = Modifier.weight(1f)
                    )
                    SeatSummaryPill(
                        label = "Shifts",
                        count = partialCount,
                        dotColor = SeatBookedYellow,
                        modifier = Modifier.weight(1f)
                    )
                    SeatSummaryPill(
                        label = "Full Day",
                        count = fullDayCount,
                        dotColor = SeatFullDayGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Color & dot-order legend card
        Surface(
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineSubtle),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotItem(color = SeatAvailableGrey, label = "Available")
                    LegendDotItem(color = SeatBookedYellow, label = "Booked")
                    LegendDotItem(color = SeatFullDayGreen, label = "Full Day")
                }
                Text(
                    text = "Dot order: Morning · Noon · Afternoon · Evening · Full Day",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            items(SeatFilter.entries) { filter ->
                val isSelected = activeFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { activeFilter = filter },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = SurfaceWhite,
                        containerColor = SurfaceWhite,
                        labelColor = TextNavy
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = OutlineWarm,
                        selectedBorderColor = NavyPrimary
                    ),
                    modifier = Modifier.testTag(filter.tag)
                )
            }
        }

        if (displayedSeats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No seats match the selected filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 68.dp),
                contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("seats_grid")
            ) {
                items(displayedSeats, key = { it.seatNumber }) { seat ->
                    SeatGridTile(
                        seat = seat,
                        onClick = {
                            selectedSeatNumber = seat.seatNumber
                            pendingAssignShift = null
                            assignErrorMessage = null
                        }
                    )
                }
            }
        }
    }

    // Seat selection bottom sheet
    if (selectedSeat != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                selectedSeatNumber = null
                pendingAssignShift = null
                assignErrorMessage = null
            },
            sheetState = sheetState,
            containerColor = CreamBackground,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            SeatDetailSheetContent(
                seat = selectedSeat,
                isSubmitting = isSubmitting,
                onBookShiftClick = { shift ->
                    assignErrorMessage = null
                    pendingAssignShift = shift
                },
                onReleaseShiftClick = { shift ->
                    if (!isSubmitting) {
                        isSubmitting = true
                        scope.launch {
                            onReleaseSeatShift(selectedSeat.seatNumber, shift)
                            isSubmitting = false
                        }
                    }
                },
                onClose = {
                    selectedSeatNumber = null
                    pendingAssignShift = null
                    assignErrorMessage = null
                }
            )
        }
    }

    // Student picker dialog for booking an available shift
    val shiftToAssign = pendingAssignShift
    if (selectedSeat != null && shiftToAssign != null) {
        AssignSeatStudentDialog(
            seat = selectedSeat,
            shift = shiftToAssign,
            students = students,
            existingSeatSummaryByStudent = existingSeatSummaryByStudent,
            errorMessage = assignErrorMessage,
            isSubmitting = isSubmitting,
            onSelectStudent = { student ->
                if (!isSubmitting) {
                    isSubmitting = true
                    assignErrorMessage = null
                    scope.launch {
                        when (val result = onAssignSeatShift(selectedSeat.seatNumber, shiftToAssign, student.student.id)) {
                            is SeatBookingResult.Success -> {
                                pendingAssignShift = null
                                assignErrorMessage = null
                            }
                            is SeatBookingResult.Error -> {
                                assignErrorMessage = result.message
                            }
                        }
                        isSubmitting = false
                    }
                }
            },
            onDismiss = {
                pendingAssignShift = null
                assignErrorMessage = null
            }
        )
    }
}

@Composable
private fun SeatSummaryPill(
    label: String,
    count: Int,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceWhite.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SurfaceWhite.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = TextNavy
        )
    }
}

@Composable
private fun SeatGridTile(
    seat: SeatState,
    onClick: () -> Unit
) {
    val bgColor = when {
        seat.isFullDay -> SeatFullDayGreenContainer
        seat.hasAnyBooking -> SeatBookedYellowContainer
        else -> SurfaceWhite
    }
    val borderColor = when {
        seat.isFullDay -> SeatFullDayGreen.copy(alpha = 0.65f)
        seat.hasAnyBooking -> SeatBookedYellow.copy(alpha = 0.85f)
        else -> OutlineWarm
    }
    val seatStatusDescription = when {
        seat.isFullDay -> "Seat ${seat.seatLabel}, Full Day booked"
        seat.hasAnyBooking -> "Seat ${seat.seatLabel}, ${seat.bookedIndividualCount} shift booked"
        else -> "Seat ${seat.seatLabel}, all shifts available"
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (seat.hasAnyBooking) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = seatStatusDescription }
            .testTag("seat_card_${seat.seatLabel}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Five dots strictly ABOVE the seat number in exact order:
            // Morning, Noon, Afternoon, Evening, Full Day
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SeatUtils.SHIFT_ORDER.forEach { shift ->
                    val dotColorEnum = seat.dotColorFor(shift)
                    val dotColor = dotColorEnum.toComposeColor()
                    val dotLabel = when (dotColorEnum) {
                        SeatDotColor.GREEN -> "Full Day"
                        SeatDotColor.YELLOW -> "Booked"
                        SeatDotColor.GREY -> "Available"
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(
                                width = 0.5.dp,
                                color = Color.Black.copy(alpha = 0.08f),
                                shape = CircleShape
                            )
                            .semantics {
                                contentDescription = "Seat ${seat.seatLabel} ${shift.label} $dotLabel"
                            }
                            .testTag("seat_dot_${seat.seatLabel}_${shift.name.lowercase()}")
                    )
                }
            }

            Text(
                text = seat.seatLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (seat.isFullDay) SeatFullDayGreen else TextNavy,
                modifier = Modifier.testTag("seat_number_${seat.seatLabel}")
            )
        }
    }
}

@Composable
private fun SeatDetailSheetContent(
    seat: SeatState,
    isSubmitting: Boolean,
    onBookShiftClick: (ShiftTime) -> Unit,
    onReleaseShiftClick: (ShiftTime) -> Unit,
    onClose: () -> Unit
) {
    val statusBadgeText = when {
        seat.isFullDay -> "Full Day Occupied"
        seat.hasAnyBooking -> "${seat.bookedIndividualCount} of 4 shifts booked"
        else -> "All shifts available"
    }
    val statusBadgeBg = when {
        seat.isFullDay -> SeatFullDayGreenContainer
        seat.hasAnyBooking -> SeatBookedYellowContainer
        else -> NavyContainer
    }
    val statusBadgeFg = when {
        seat.isFullDay -> SeatFullDayGreen
        seat.hasAnyBooking -> GoldDeep
        else -> NavyPrimary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
            .testTag("seat_detail_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = seat.seatLabel,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = statusBadgeFg
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Seat ${seat.seatLabel}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextNavy
                )
                Text(
                    text = statusBadgeText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = statusBadgeFg
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_seat_detail_sheet")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close seat details",
                    tint = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Preview of the 5 dots inside sheet
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SeatUtils.SHIFT_ORDER.forEach { shift ->
                    val dotColor = seat.dotColorFor(shift).toComposeColor()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (shift) {
                                ShiftTime.FULL_DAY -> "Full"
                                ShiftTime.AFTERNOON -> "Aftn"
                                else -> shift.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            seat.slots.forEach { slot ->
                SeatShiftRowCard(
                    slot = slot,
                    seatIsFullDay = seat.isFullDay,
                    isSubmitting = isSubmitting,
                    onBookClick = { onBookShiftClick(slot.shift) },
                    onReleaseClick = { onReleaseShiftClick(slot.shift) }
                )
            }
        }
    }
}

@Composable
private fun SeatShiftRowCard(
    slot: SeatShiftSlot,
    seatIsFullDay: Boolean,
    isSubmitting: Boolean,
    onBookClick: () -> Unit,
    onReleaseClick: () -> Unit
) {
    val dotColor = when {
        seatIsFullDay -> SeatFullDayGreen
        slot.isBooked -> SeatBookedYellow
        else -> SeatAvailableGrey
    }
    val cardBg = when {
        slot.isBooked && slot.shift == ShiftTime.FULL_DAY -> SeatFullDayGreenContainer
        slot.isBooked -> SeatBookedYellowContainer
        else -> SurfaceWhite
    }
    val borderColor = when {
        slot.isBooked && slot.shift == ShiftTime.FULL_DAY -> SeatFullDayGreen.copy(alpha = 0.55f)
        slot.isBooked -> SeatBookedYellow.copy(alpha = 0.7f)
        else -> OutlineWarm
    }
    val shiftTag = slot.shift.name.lowercase()

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("seat_shift_row_$shiftTag")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slot.shift.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextNavy
                )
                when {
                    slot.isBooked -> {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = if (slot.shift == ShiftTime.FULL_DAY) SeatFullDayGreen else GoldDeep,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = slot.studentName.orEmpty().ifBlank { "Assigned Student" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("seat_shift_student_$shiftTag")
                            )
                        }
                        Text(
                            text = "Reg: ${slot.registrationNumber.orEmpty().ifBlank { "-" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.testTag("seat_shift_reg_$shiftTag")
                        )
                    }
                    slot.isBlockedByFullDay -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = SeatFullDayGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Occupied by Full Day",
                                style = MaterialTheme.typography.bodySmall,
                                color = SeatFullDayGreen
                            )
                        }
                    }
                    slot.isBlockedByIndividualShifts -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Resolve booked shifts first",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Available",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))
            when {
                slot.isBooked -> {
                    OutlinedButton(
                        onClick = onReleaseClick,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ExpiredCrimson.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ExpiredCrimson
                        ),
                        modifier = Modifier.testTag("shift_release_button_$shiftTag")
                    ) {
                        Text(
                            text = if (slot.shift == ShiftTime.FULL_DAY) "Cancel Full Day" else "Release",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
                slot.isAvailable -> {
                    Button(
                        onClick = onBookClick,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (slot.shift == ShiftTime.FULL_DAY) SeatFullDayGreen else NavyPrimary,
                            contentColor = SurfaceWhite
                        ),
                        modifier = Modifier.testTag("shift_book_button_$shiftTag")
                    ) {
                        Text(
                            text = "Book",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("shift_book_button_$shiftTag")
                    ) {
                        Text(
                            text = "Blocked",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

private fun SeatDotColor.toComposeColor(): Color = when (this) {
    SeatDotColor.GREY -> SeatAvailableGrey
    SeatDotColor.YELLOW -> SeatBookedYellow
    SeatDotColor.GREEN -> SeatFullDayGreen
}
