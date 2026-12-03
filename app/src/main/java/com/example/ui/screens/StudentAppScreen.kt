package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Deck
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Deck
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BookingEntity
import com.example.data.local.StudentEntity
import com.example.data.local.VenueSpace
import com.example.ui.components.CopperplateHeader
import com.example.ui.state.BookingFormState
import com.example.ui.state.StudentTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAppScreen(
    student: StudentEntity,
    activeTab: StudentTab,
    studentBookings: List<BookingEntity>,
    approvedBookings: List<BookingEntity>,
    calendarYear: Int,
    calendarMonth: Int,
    selectedCalendarDateIso: String,
    bookingFormState: BookingFormState,
    onSelectTab: (StudentTab) -> Unit,
    onSelectCalendarDate: (String) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEventTitleChange: (String) -> Unit,
    onOrganizationChange: (String) -> Unit,
    onVenueChange: (VenueSpace) -> Unit,
    onDateChange: (String) -> Unit,
    onStartTimeChange: (Int) -> Unit,
    onEndTimeChange: (Int) -> Unit,
    onGuestCountChange: (String) -> Unit,
    onSetupNotesChange: (String) -> Unit,
    onSubmitBooking: () -> Unit,
    onCancelPendingBooking: (Long) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabItems = listOf(
        StudentNavItem(StudentTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        StudentNavItem(StudentTab.CALENDAR, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        StudentNavItem(StudentTab.BOOKINGS, Icons.Filled.EventNote, Icons.Outlined.EventNote),
        StudentNavItem(StudentTab.FIFTH_DECK, Icons.Filled.Deck, Icons.Outlined.Deck)
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            CopperplateHeader(
                                text = "AIMS Banquet",
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "Student Portal • ${student.studentNo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("student_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.btn_logout),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        tabItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                modifier = Modifier.testTag("student_nav_${item.tab.name.lowercase()}")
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
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        tabItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                modifier = Modifier.testTag("student_rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        StudentTab.DASHBOARD -> StudentDashboardTab(
                            student = student,
                            studentBookings = studentBookings,
                            onGoToBookHall = { onSelectTab(StudentTab.BOOKINGS) },
                            onGoToFifthDeck = { onSelectTab(StudentTab.FIFTH_DECK) }
                        )
                        StudentTab.CALENDAR -> CalendarTab(
                            year = calendarYear,
                            monthZeroBased = calendarMonth,
                            selectedDateIso = selectedCalendarDateIso,
                            approvedBookings = approvedBookings,
                            onSelectDate = onSelectCalendarDate,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth
                        )
                        StudentTab.BOOKINGS -> BookingsTab(
                            formState = bookingFormState,
                            studentBookings = studentBookings,
                            onEventTitleChange = onEventTitleChange,
                            onOrganizationChange = onOrganizationChange,
                            onVenueChange = onVenueChange,
                            onDateChange = onDateChange,
                            onStartTimeChange = onStartTimeChange,
                            onEndTimeChange = onEndTimeChange,
                            onGuestCountChange = onGuestCountChange,
                            onSetupNotesChange = onSetupNotesChange,
                            onSubmitBooking = onSubmitBooking,
                            onCancelPendingBooking = onCancelPendingBooking
                        )
                        StudentTab.FIFTH_DECK -> FifthDeckTab(
                            approvedBookings = approvedBookings,
                            onReserveFifthDeck = {
                                onVenueChange(VenueSpace.FIFTH_DECK)
                                onSelectTab(StudentTab.BOOKINGS)
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class StudentNavItem(
    val tab: StudentTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
