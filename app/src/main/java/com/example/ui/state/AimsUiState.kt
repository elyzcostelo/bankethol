package com.example.ui.state

import com.example.data.local.AdminEntity
import com.example.data.local.BookingEntity
import com.example.data.local.StudentEntity
import com.example.data.local.VenueSpace
import com.example.util.DateTimeUtils

object AimsRoutes {
    const val ROUTE_PORTAL_GATEWAY = "portal_gateway"
    const val ROUTE_STUDENT_AUTH = "student_auth"
    const val ROUTE_ADMIN_AUTH = "admin_auth"
    const val ROUTE_STUDENT_APP = "student_app"
    const val ROUTE_ADMIN_APP = "admin_app"
}

enum class StudentTab(val label: String) {
    DASHBOARD("Dashboard"),
    CALENDAR("Calendar"),
    BOOKINGS("Bookings"),
    FIFTH_DECK("5th Deck")
}

enum class AdminBookingFilter(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    DECLINED("Declined"),
    ALL("All")
}

sealed interface SessionBootstrapState {
    data object Loading : SessionBootstrapState
    data object Unauthenticated : SessionBootstrapState
    data class AuthenticatedStudent(val student: StudentEntity) : SessionBootstrapState
    data class AuthenticatedAdmin(val admin: AdminEntity) : SessionBootstrapState
}

data class BookingFormState(
    val eventTitle: String = "",
    val organizationOrCourse: String = "",
    val venue: VenueSpace = VenueSpace.BANQUET_MAIN,
    val eventDateIso: String = DateTimeUtils.todayIso(),
    val startTimeMinutes: Int = 9 * 60,   // Default 9:00 AM, freely editable via TimePicker
    val endTimeMinutes: Int = 12 * 60,    // Default 12:00 PM, freely editable via TimePicker
    val guestCountText: String = "80",
    val setupNotes: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isRegisterMode: Boolean = false,
    val autoLoginInProgress: Boolean = false
)

data class CoordinatorUiState(
    val selectedFilter: AdminBookingFilter = AdminBookingFilter.PENDING,
    val allBookings: List<BookingEntity> = emptyList(),
    val filteredBookings: List<BookingEntity> = emptyList(),
    val feedbackMessage: String? = null
)
