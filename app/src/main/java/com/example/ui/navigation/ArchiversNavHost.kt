package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.LedgerProtectionDialog
import com.example.ui.screens.AddEditStudentScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PaymentAuditLogScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SeatsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentDetailScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.UiEvent

object Routes {
    const val HOME = "home"
    const val STUDENTS = "students"
    const val SEATS = "seats"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val ADD_STUDENT = "add_student"
    const val EDIT_STUDENT = "edit_student/{studentId}"
    const val STUDENT_DETAIL = "student_detail/{studentId}"
    const val PAYMENT_AUDIT_LOG = "payment_audit_log"

    fun editStudent(studentId: Long) = "edit_student/$studentId"
    fun studentDetail(studentId: Long) = "student_detail/$studentId"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelTab(Routes.STUDENTS, "Students", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_students"),
    TopLevelTab(Routes.SEATS, "Seats", Icons.Filled.EventSeat, Icons.Outlined.EventSeat, "nav_seats"),
    TopLevelTab(Routes.REPORTS, "Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    TopLevelTab(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun ArchiversAppRoot(
    viewModel: LibraryViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomOrRailNav = currentRoute in TOP_LEVEL_TABS.map { it.route }

    val libraryInfo by viewModel.libraryInfo.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val filteredStudents by viewModel.filteredStudents.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val seatStates by viewModel.seatStates.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.studentFilter.collectAsStateWithLifecycle()
    val reportSnapshot by viewModel.reportSnapshot.collectAsStateWithLifecycle()
    val allPayments by viewModel.allPaymentDetails.collectAsStateWithLifecycle()
    val securityPinStatus by viewModel.securityPinStatus.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

    var blockedDeleteState by remember { mutableStateOf<Triple<Long, String, Pair<Int, Double>>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.StudentDeleteBlocked -> {
                    blockedDeleteState = Triple(
                        event.studentId,
                        event.studentName,
                        event.paymentCount to event.totalPaid
                    )
                }
                is UiEvent.StudentDeletedSuccess -> {
                    if (navController.currentDestination?.route == Routes.STUDENT_DETAIL) {
                        navController.popBackStack()
                    }
                }
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CreamBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomOrRailNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = SurfaceWhite,
                        tonalElevation = 4.dp
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyPrimary,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = GoldLightContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBottomOrRailNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = SurfaceWhite
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyPrimary,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = GoldLightContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            DashboardScreen(
                                libraryInfo = libraryInfo,
                                stats = dashboardStats,
                                onAddStudentClick = { navController.navigate(Routes.ADD_STUDENT) },
                                onNavigateStudentsWithFilter = { filter ->
                                    viewModel.updateStudentFilter(filter)
                                    navigateTopLevel(Routes.STUDENTS)
                                },
                                onNavigateReports = { navigateTopLevel(Routes.REPORTS) },
                                onStudentClick = { id ->
                                    navController.navigate(Routes.studentDetail(id))
                                }
                            )
                        }

                        composable(Routes.STUDENTS) {
                            StudentsScreen(
                                students = filteredStudents,
                                searchQuery = searchQuery,
                                activeFilter = activeFilter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onFilterChange = viewModel::updateStudentFilter,
                                onAddStudentClick = { navController.navigate(Routes.ADD_STUDENT) },
                                onStudentClick = { id ->
                                    navController.navigate(Routes.studentDetail(id))
                                },
                                onEditStudent = { id ->
                                    navController.navigate(Routes.editStudent(id))
                                },
                                onToggleArchive = viewModel::setStudentArchived,
                                onDeleteStudentRequest = viewModel::deleteStudent
                            )
                        }

                        composable(Routes.SEATS) {
                            SeatsScreen(
                                seats = seatStates,
                                students = allStudents,
                                onAssignSeatShift = viewModel::assignSeatShift,
                                onReleaseSeatShift = viewModel::releaseSeatShift
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                snapshot = reportSnapshot,
                                allPayments = allPayments,
                                isSecurityPinConfigured = securityPinStatus.isConfigured,
                                onSelectDate = viewModel::updateReportDate,
                                onShiftMonth = viewModel::shiftReportMonth,
                                onStudentClick = { id ->
                                    navController.navigate(Routes.studentDetail(id))
                                },
                                onDeletedStudentPaymentClick = {
                                    viewModel.notifyMessage(
                                        "This student profile was deleted. Historical payment records are preserved."
                                    )
                                },
                                onOpenAuditLog = {
                                    navController.navigate(Routes.PAYMENT_AUDIT_LOG)
                                },
                                onSetupSecurityPin = viewModel::setupInitialSecurityPin,
                                onVerifySecurityPin = viewModel::verifySecurityPin,
                                onUpdatePaymentAuthorized = viewModel::updatePaymentAuthorized,
                                onDeletePaymentAuthorized = viewModel::deletePaymentAuthorized
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                libraryInfo = libraryInfo,
                                isSecurityPinConfigured = securityPinStatus.isConfigured,
                                onSaveLibraryInfo = viewModel::saveLibraryInfo,
                                onSetupSecurityPin = viewModel::setupInitialSecurityPin,
                                onChangeSecurityPin = viewModel::changeSecurityPin,
                                onOpenAuditLog = {
                                    navController.navigate(Routes.PAYMENT_AUDIT_LOG)
                                },
                                onGenerateBackupJson = viewModel::generateBackupJson,
                                onParseBackupPreview = viewModel::parseBackupPreview,
                                onConfirmRestoreBackup = viewModel::restoreFromBackup,
                                onGenerateStudentsCsv = viewModel::generateStudentsCsv,
                                onGeneratePaymentsCsv = viewModel::generatePaymentsCsv,
                                onNotifyMessage = viewModel::notifyMessage
                            )
                        }

                        composable(Routes.PAYMENT_AUDIT_LOG) {
                            PaymentAuditLogScreen(
                                auditLogs = auditLogs,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ADD_STUDENT) {
                            AddEditStudentScreen(
                                existingStudent = null,
                                libraryInfo = libraryInfo,
                                onBack = { navController.popBackStack() },
                                onSaveNewStudent = { name, mobile, regNo, seatNo, shifts, notes, assignPlan, planLabel, start, expiry, fee, discount, paid, mode, payDate, txnId, payNote ->
                                    viewModel.addStudent(
                                        fullName = name,
                                        mobileNumber = mobile,
                                        registrationNumber = regNo,
                                        seatNumber = seatNo,
                                        shiftTimes = shifts,
                                        notes = notes,
                                        assignMembership = assignPlan,
                                        planLabel = planLabel,
                                        startEpochDay = start,
                                        expiryEpochDay = expiry,
                                        totalFee = fee,
                                        discountAmount = discount,
                                        initialPaidAmount = paid,
                                        paymentMode = mode,
                                        paymentEpochDay = payDate,
                                        upiTransactionId = txnId,
                                        paymentNote = payNote,
                                        onSaved = { createdId ->
                                            navController.popBackStack()
                                            navController.navigate(Routes.studentDetail(createdId))
                                        }
                                    )
                                },
                                onUpdateExistingStudent = { _, _, _, _, _, _, _ -> }
                            )
                        }

                        composable(
                            route = Routes.EDIT_STUDENT,
                            arguments = listOf(navArgument("studentId") { type = NavType.LongType })
                        ) { entry ->
                            val studentId = entry.arguments?.getLong("studentId") ?: -1L
                            val detail by viewModel.observeStudentDetail(studentId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            AddEditStudentScreen(
                                existingStudent = detail,
                                libraryInfo = libraryInfo,
                                onBack = { navController.popBackStack() },
                                onSaveNewStudent = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                                onUpdateExistingStudent = { id, name, mobile, regNo, seatNo, shifts, notes ->
                                    viewModel.updateStudent(
                                        studentId = id,
                                        fullName = name,
                                        mobileNumber = mobile,
                                        registrationNumber = regNo,
                                        seatNumber = seatNo,
                                        shiftTimes = shifts,
                                        notes = notes,
                                        onSaved = { navController.popBackStack() }
                                    )
                                }
                            )
                        }

                        composable(
                            route = Routes.STUDENT_DETAIL,
                            arguments = listOf(navArgument("studentId") { type = NavType.LongType })
                        ) { entry ->
                            val studentId = entry.arguments?.getLong("studentId") ?: -1L
                            val detail by viewModel.observeStudentDetail(studentId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            StudentDetailScreen(
                                summary = detail,
                                libraryInfo = libraryInfo,
                                onBack = { navController.popBackStack() },
                                onEditStudent = { id ->
                                    navController.navigate(Routes.editStudent(id))
                                },
                                onToggleArchive = viewModel::setStudentArchived,
                                onDeleteStudentRequest = viewModel::deleteStudent,
                                onRecordPayment = viewModel::recordPayment,
                                onRenewMembership = viewModel::renewMembership,
                                isSecurityPinConfigured = securityPinStatus.isConfigured,
                                onSetupSecurityPin = viewModel::setupInitialSecurityPin,
                                onVerifySecurityPin = viewModel::verifySecurityPin,
                                onUpdatePaymentAuthorized = viewModel::updatePaymentAuthorized,
                                onDeletePaymentAuthorized = viewModel::deletePaymentAuthorized
                            )
                        }
                    }
                }
            }
        }
    }

    if (blockedDeleteState != null) {
        val (studentId, studentName, meta) = blockedDeleteState!!
        LedgerProtectionDialog(
            studentName = studentName,
            paymentCount = meta.first,
            totalPaid = meta.second,
            onArchiveInstead = {
                if (studentId > 0L) {
                    viewModel.setStudentArchived(studentId, studentName, true)
                }
                blockedDeleteState = null
            },
            onConfirmPermanentDelete = {
                if (studentId > 0L) {
                    viewModel.deleteStudentPreservingPayments(studentId, studentName)
                }
                blockedDeleteState = null
            },
            onDismiss = { blockedDeleteState = null }
        )
    }
}
