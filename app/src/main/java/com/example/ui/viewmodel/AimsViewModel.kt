package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookingEntity
import com.example.data.local.BookingStatus
import com.example.data.local.StudentEntity
import com.example.data.local.VenueSpace
import com.example.data.repository.ActiveAccount
import com.example.data.repository.AimsRepository
import com.example.data.session.PortalRole
import com.example.ui.state.AdminBookingFilter
import com.example.ui.state.AuthUiState
import com.example.ui.state.BookingFormState
import com.example.ui.state.CoordinatorUiState
import com.example.ui.state.SessionBootstrapState
import com.example.ui.state.StudentTab
import com.example.util.DateTimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class AimsViewModel(private val repository: AimsRepository) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionBootstrapState>(SessionBootstrapState.Loading)
    val sessionState: StateFlow<SessionBootstrapState> = _sessionState.asStateFlow()

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _studentTab = MutableStateFlow(StudentTab.DASHBOARD)
    val studentTab: StateFlow<StudentTab> = _studentTab.asStateFlow()

    private val _bookingForm = MutableStateFlow(BookingFormState())
    val bookingForm: StateFlow<BookingFormState> = _bookingForm.asStateFlow()

    private val _adminFilter = MutableStateFlow(AdminBookingFilter.PENDING)
    private val _adminFeedback = MutableStateFlow<String?>(null)

    private val todayCal = Calendar.getInstance()
    private val _calendarYear = MutableStateFlow(todayCal.get(Calendar.YEAR))
    val calendarYear: StateFlow<Int> = _calendarYear.asStateFlow()

    private val _calendarMonth = MutableStateFlow(todayCal.get(Calendar.MONTH))
    val calendarMonth: StateFlow<Int> = _calendarMonth.asStateFlow()

    private val _selectedCalendarDateIso = MutableStateFlow(DateTimeUtils.todayIso())
    val selectedCalendarDateIso: StateFlow<String> = _selectedCalendarDateIso.asStateFlow()

    val adminAutoLoginEnabled: StateFlow<Boolean> = repository.sessionFlow
        .map { it.adminAutoLoginEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val allBookings: StateFlow<List<BookingEntity>> = repository.observeAllBookings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val approvedBookings: StateFlow<List<BookingEntity>> = allBookings
        .map { list -> list.filter { it.status == BookingStatus.APPROVED.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentStudentBookings: StateFlow<List<BookingEntity>> = _sessionState
        .map { state -> (state as? SessionBootstrapState.AuthenticatedStudent)?.student?.studentNo.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { studentNo ->
            if (studentNo.isBlank()) flowOf(emptyList()) else repository.observeBookingsForStudent(studentNo)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveStudentProfile: StateFlow<StudentEntity?> = _sessionState
        .map { state -> (state as? SessionBootstrapState.AuthenticatedStudent)?.student?.studentNo.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { studentNo ->
            if (studentNo.isBlank()) flowOf(null) else repository.observeStudent(studentNo)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val coordinatorUiState: StateFlow<CoordinatorUiState> = combine(
        allBookings,
        _adminFilter,
        _adminFeedback
    ) { bookings, filter, feedback ->
        val filtered = when (filter) {
            AdminBookingFilter.PENDING -> bookings.filter { it.status == BookingStatus.PENDING.name }
            AdminBookingFilter.APPROVED -> bookings.filter { it.status == BookingStatus.APPROVED.name }
            AdminBookingFilter.DECLINED -> bookings.filter { it.status == BookingStatus.DECLINED.name }
            AdminBookingFilter.ALL -> bookings
        }
        CoordinatorUiState(
            selectedFilter = filter,
            allBookings = bookings,
            filteredBookings = filtered,
            feedbackMessage = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CoordinatorUiState())

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
            repository.sessionFlow.collect { session ->
                if (!session.isAuthenticated) {
                    _sessionState.value = SessionBootstrapState.Unauthenticated
                } else {
                    when (val resolved = repository.verifyActiveSession(session)) {
                        is ActiveAccount.Student -> {
                            _sessionState.value = SessionBootstrapState.AuthenticatedStudent(resolved.student)
                        }
                        is ActiveAccount.Admin -> {
                            _sessionState.value = SessionBootstrapState.AuthenticatedAdmin(resolved.admin)
                        }
                        null -> {
                            repository.logout()
                            _sessionState.value = SessionBootstrapState.Unauthenticated
                        }
                    }
                }
            }
        }
    }

    fun selectStudentTab(tab: StudentTab) {
        _studentTab.value = tab
    }

    fun toggleStudentAuthMode(isRegister: Boolean) {
        _authUiState.update {
            it.copy(isRegisterMode = isRegister, errorMessage = null)
        }
    }

    fun clearAuthError() {
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun loginStudent(studentNo: String, password: String) {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.loginStudent(studentNo, password)
            result.fold(
                onSuccess = { student ->
                    _studentTab.value = StudentTab.DASHBOARD
                    _authUiState.update { it.copy(isLoading = false, errorMessage = null) }
                    _sessionState.value = SessionBootstrapState.AuthenticatedStudent(student)
                },
                onFailure = { error ->
                    _authUiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Sign in failed.")
                    }
                }
            )
        }
    }

    fun registerStudent(
        studentNo: String,
        fullName: String,
        department: String,
        yearLevel: String,
        contactNumber: String,
        password: String,
        confirmPassword: String
    ) {
        if (password != confirmPassword) {
            _authUiState.update { it.copy(errorMessage = "Passwords do not match.") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.registerStudent(
                studentNoRaw = studentNo,
                fullNameRaw = fullName,
                departmentRaw = department,
                yearLevelRaw = yearLevel,
                contactNumberRaw = contactNumber,
                password = password
            )
            result.fold(
                onSuccess = { student ->
                    _studentTab.value = StudentTab.DASHBOARD
                    _authUiState.update {
                        it.copy(isLoading = false, errorMessage = null, isRegisterMode = false)
                    }
                    _sessionState.value = SessionBootstrapState.AuthenticatedStudent(student)
                },
                onFailure = { error ->
                    _authUiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Registration failed.")
                    }
                }
            )
        }
    }

    fun loginAdmin(username: String, password: String) {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, errorMessage = null, autoLoginInProgress = false) }
            val result = repository.loginAdmin(username, password)
            result.fold(
                onSuccess = { admin ->
                    _authUiState.update { it.copy(isLoading = false, errorMessage = null) }
                    _sessionState.value = SessionBootstrapState.AuthenticatedAdmin(admin)
                },
                onFailure = { error ->
                    _authUiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Coordinator sign in failed.")
                    }
                }
            )
        }
    }

    fun triggerAutomaticAdminLogin() {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, autoLoginInProgress = true, errorMessage = null) }
            delay(450L)
            if (!_authUiState.value.autoLoginInProgress) return@launch
            val result = repository.performAutoAdminLogin()
            result.fold(
                onSuccess = { admin ->
                    _authUiState.update {
                        it.copy(isLoading = false, autoLoginInProgress = false, errorMessage = null)
                    }
                    _sessionState.value = SessionBootstrapState.AuthenticatedAdmin(admin)
                },
                onFailure = { error ->
                    _authUiState.update {
                        it.copy(
                            isLoading = false,
                            autoLoginInProgress = false,
                            errorMessage = error.message ?: "Automatic admin login failed."
                        )
                    }
                }
            )
        }
    }

    fun cancelAutoAdminLogin() {
        _authUiState.update { it.copy(isLoading = false, autoLoginInProgress = false) }
    }

    fun setAdminAutoLoginEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAdminAutoLoginEnabled(enabled)
            if (!enabled) {
                cancelAutoAdminLogin()
            }
        }
    }

    fun logout(disableAutoLoginOnce: Boolean = false) {
        viewModelScope.launch {
            if (disableAutoLoginOnce) {
                repository.setAdminAutoLoginEnabled(false)
            }
            repository.logout()
            _authUiState.value = AuthUiState()
            _bookingForm.value = BookingFormState()
            _sessionState.value = SessionBootstrapState.Unauthenticated
        }
    }

    // Calendar navigation
    fun selectCalendarDate(dateIso: String) {
        _selectedCalendarDateIso.value = dateIso
    }

    fun previousMonth() {
        val currentMonth = _calendarMonth.value
        if (currentMonth == Calendar.JANUARY) {
            _calendarMonth.value = Calendar.DECEMBER
            _calendarYear.value -= 1
        } else {
            _calendarMonth.value = currentMonth - 1
        }
    }

    fun nextMonth() {
        val currentMonth = _calendarMonth.value
        if (currentMonth == Calendar.DECEMBER) {
            _calendarMonth.value = Calendar.JANUARY
            _calendarYear.value += 1
        } else {
            _calendarMonth.value = currentMonth + 1
        }
    }

    // Booking Form updates
    fun updateEventTitle(title: String) {
        _bookingForm.update { it.copy(eventTitle = title, errorMessage = null, successMessage = null) }
    }

    fun updateOrganization(org: String) {
        _bookingForm.update { it.copy(organizationOrCourse = org, errorMessage = null, successMessage = null) }
    }

    fun updateVenue(venue: VenueSpace) {
        _bookingForm.update { it.copy(venue = venue, errorMessage = null, successMessage = null) }
    }

    fun updateBookingDate(dateIso: String) {
        _bookingForm.update { it.copy(eventDateIso = dateIso, errorMessage = null, successMessage = null) }
    }

    fun updateStartTime(minutesFromMidnight: Int) {
        _bookingForm.update { state ->
            val adjustedEnd = if (state.endTimeMinutes <= minutesFromMidnight) {
                (minutesFromMidnight + 120).coerceAtMost(23 * 60 + 45)
            } else {
                state.endTimeMinutes
            }
            state.copy(
                startTimeMinutes = minutesFromMidnight,
                endTimeMinutes = adjustedEnd,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun updateEndTime(minutesFromMidnight: Int) {
        _bookingForm.update { it.copy(endTimeMinutes = minutesFromMidnight, errorMessage = null, successMessage = null) }
    }

    fun updateGuestCount(countText: String) {
        val digitsOnly = countText.filter { it.isDigit() }.take(3)
        _bookingForm.update { it.copy(guestCountText = digitsOnly, errorMessage = null, successMessage = null) }
    }

    fun updateSetupNotes(notes: String) {
        _bookingForm.update { it.copy(setupNotes = notes, errorMessage = null, successMessage = null) }
    }

    fun submitBooking() {
        val student = (_sessionState.value as? SessionBootstrapState.AuthenticatedStudent)?.student ?: return
        val form = _bookingForm.value
        val guests = form.guestCountText.toIntOrNull() ?: 0

        viewModelScope.launch {
            _bookingForm.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val result = repository.createBooking(
                student = student,
                eventTitleRaw = form.eventTitle,
                organizationRaw = form.organizationOrCourse,
                venue = form.venue,
                eventDateIso = form.eventDateIso,
                startTimeMinutes = form.startTimeMinutes,
                endTimeMinutes = form.endTimeMinutes,
                guestCount = guests,
                setupNotesRaw = form.setupNotes
            )
            result.fold(
                onSuccess = {
                    _bookingForm.value = BookingFormState(
                        eventDateIso = form.eventDateIso,
                        successMessage = "Reservation submitted for Coordinator approval."
                    )
                },
                onFailure = { error ->
                    _bookingForm.update {
                        it.copy(isSubmitting = false, errorMessage = error.message ?: "Unable to submit booking.")
                    }
                }
            )
        }
    }

    fun cancelPendingBooking(bookingId: Long) {
        val studentNo = (_sessionState.value as? SessionBootstrapState.AuthenticatedStudent)?.student?.studentNo ?: return
        viewModelScope.launch {
            repository.cancelPendingBooking(bookingId, studentNo)
        }
    }

    // Coordinator actions
    fun setAdminFilter(filter: AdminBookingFilter) {
        _adminFilter.value = filter
    }

    fun reviewBooking(bookingId: Long, status: BookingStatus, note: String) {
        val adminUsername = (_sessionState.value as? SessionBootstrapState.AuthenticatedAdmin)?.admin?.username
            ?: "admin"
        viewModelScope.launch {
            val result = repository.reviewBooking(bookingId, status, note, adminUsername)
            result.fold(
                onSuccess = {
                    _adminFeedback.value = "Booking #${bookingId} marked as ${status.label}."
                },
                onFailure = { error ->
                    _adminFeedback.value = error.message ?: "Action failed."
                }
            )
        }
    }

    fun clearAdminFeedback() {
        _adminFeedback.value = null
    }

    companion object {
        fun provideFactory(repository: AimsRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AimsViewModel(repository) as T
                }
            }
        }
    }
}
