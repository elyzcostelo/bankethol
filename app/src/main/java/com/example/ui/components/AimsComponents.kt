package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookingEntity
import com.example.data.local.BookingStatus
import com.example.ui.theme.CopperplateHeaderFontFamily
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusDeclined
import com.example.ui.theme.StatusDeclinedBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.util.DateTimeUtils

@Composable
fun CopperplateHeader(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 20.sp,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = 2
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        fontFamily = CopperplateHeaderFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        letterSpacing = 1.4.sp,
        lineHeight = (fontSize.value * 1.25f).sp,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun StatusBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = BookingStatus.entries.firstOrNull { it.name == statusRaw } ?: BookingStatus.PENDING
    val (bgColor, fgColor) = when (status) {
        BookingStatus.APPROVED -> StatusApprovedBg to StatusApproved
        BookingStatus.PENDING -> StatusPendingBg to StatusPending
        BookingStatus.DECLINED -> StatusDeclinedBg to StatusDeclined
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Text(
            text = status.label.uppercase(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun BookingSummaryCard(
    booking: BookingEntity,
    modifier: Modifier = Modifier,
    showStudentDetails: Boolean = false,
    actionContent: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    CopperplateHeader(
                        text = booking.eventTitle,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = booking.organizationOrCourse,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(statusRaw = booking.status)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(12.dp))

            BookingMetaRow(
                icon = Icons.Outlined.LocationOn,
                text = booking.venue
            )
            Spacer(modifier = Modifier.height(6.dp))
            BookingMetaRow(
                icon = Icons.Outlined.CalendarToday,
                text = DateTimeUtils.formatIsoForDisplay(booking.eventDateIso)
            )
            Spacer(modifier = Modifier.height(6.dp))
            BookingMetaRow(
                icon = Icons.Outlined.AccessTime,
                text = DateTimeUtils.formatTimeRange(booking.startTimeMinutes, booking.endTimeMinutes)
            )
            Spacer(modifier = Modifier.height(6.dp))
            BookingMetaRow(
                icon = Icons.Outlined.Groups,
                text = "${booking.guestCount} expected guests"
            )

            if (showStudentDetails) {
                Spacer(modifier = Modifier.height(6.dp))
                BookingMetaRow(
                    icon = Icons.Outlined.Badge,
                    text = "${booking.studentName} • Student No. ${booking.studentNo} (${booking.studentDepartment})"
                )
            }

            if (booking.setupNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                BookingMetaRow(
                    icon = Icons.Outlined.Notes,
                    text = booking.setupNotes
                )
            }

            if (booking.coordinatorNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Coordinator Note: ${booking.coordinatorNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (actionContent != null) {
                Spacer(modifier = Modifier.height(12.dp))
                actionContent()
            }
        }
    }
}

@Composable
fun BookingMetaRow(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
