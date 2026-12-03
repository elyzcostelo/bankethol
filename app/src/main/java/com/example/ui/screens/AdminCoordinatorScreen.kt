package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AdminEntity
import com.example.data.local.BookingEntity
import com.example.data.local.BookingStatus
import com.example.ui.components.BookingSummaryCard
import com.example.ui.components.CopperplateHeader
import com.example.ui.state.AdminBookingFilter
import com.example.ui.state.CoordinatorUiState
import com.example.ui.theme.BrassGold
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusDeclined
import com.example.ui.theme.StatusPending

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCoordinatorScreen(
    admin: AdminEntity,
    uiState: CoordinatorUiState,
    autoLoginEnabled: Boolean,
    onSelectFilter: (AdminBookingFilter) -> Unit,
    onReviewBooking: (bookingId: Long, status: BookingStatus, note: String) -> Unit,
    onToggleAutoLogin: (Boolean) -> Unit,
    onDismissFeedback: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDecision by remember { mutableStateOf<Pair<BookingEntity, BookingStatus>?>(null) }
    var coordinatorNote by remember { mutableStateOf("") }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onDismissFeedback()
        }
    }

    val pendingCount = remember(uiState.allBookings) {
        uiState.allBookings.count { it.status == BookingStatus.PENDING.name }
    }
    val approvedCount = remember(uiState.allBookings) {
        uiState.allBookings.count { it.status == BookingStatus.APPROVED.name }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        CopperplateHeader(
                            text = "Coordinator Desk",
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${admin.displayName} (@${admin.username})",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrassGold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier.testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.btn_logout),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyPrimary)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = NavyPrimary)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = BrassGold,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CopperplateHeader(
                                    text = "Banquet Approvals",
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Auto-Login",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = autoLoginEnabled,
                                    onCheckedChange = onToggleAutoLogin,
                                    modifier = Modifier.testTag("admin_dashboard_autologin_switch")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatTile(
                                label = "PENDING",
                                value = pendingCount.toString(),
                                color = StatusPending,
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatTile(
                                label = "APPROVED",
                                value = approvedCount.toString(),
                                color = StatusApproved,
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatTile(
                                label = "TOTAL",
                                value = uiState.allBookings.size.toString(),
                                color = BrassGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AdminBookingFilter.entries) { filter ->
                        FilterChip(
                            selected = uiState.selectedFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("admin_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (uiState.filteredBookings.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inbox,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No ${uiState.selectedFilter.label.lowercase()} reservations",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Student banquet reservation requests will appear here for coordinator approval.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredBookings, key = { it.id }) { booking ->
                    BookingSummaryCard(
                        booking = booking,
                        showStudentDetails = true,
                        actionContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (booking.status != BookingStatus.APPROVED.name) {
                                    Button(
                                        onClick = {
                                            coordinatorNote = booking.coordinatorNote
                                            pendingDecision = booking to BookingStatus.APPROVED
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusApproved),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("admin_approve_${booking.id}")
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Approve")
                                    }
                                }
                                if (booking.status != BookingStatus.DECLINED.name) {
                                    OutlinedButton(
                                        onClick = {
                                            coordinatorNote = booking.coordinatorNote
                                            pendingDecision = booking to BookingStatus.DECLINED
                                        },
                                        border = BorderStroke(1.dp, StatusDeclined),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDeclined),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("admin_decline_${booking.id}")
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Decline")
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    pendingDecision?.let { (booking, targetStatus) ->
        AlertDialog(
            onDismissRequest = { pendingDecision = null },
            title = {
                CopperplateHeader(
                    text = if (targetStatus == BookingStatus.APPROVED) {
                        "Approve Reservation"
                    } else {
                        "Decline Reservation"
                    },
                    fontSize = 15.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = "${booking.eventTitle} (${booking.studentName} • ${booking.studentNo})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = coordinatorNote,
                        onValueChange = { coordinatorNote = it },
                        label = { Text("Coordinator Remarks (Optional)") },
                        placeholder = {
                            Text(
                                if (targetStatus == BookingStatus.APPROVED) {
                                    "Approved. Coordinate setup with facilities 1 hour prior."
                                } else {
                                    "Please select an alternate date or time slot."
                                }
                            )
                        },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_decision_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewBooking(booking.id, targetStatus, coordinatorNote)
                        pendingDecision = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (targetStatus == BookingStatus.APPROVED) StatusApproved else StatusDeclined
                    ),
                    modifier = Modifier.testTag("admin_confirm_decision_button")
                ) {
                    Text(if (targetStatus == BookingStatus.APPROVED) "Confirm Approval" else "Confirm Decline")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDecision = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}
