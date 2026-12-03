package com.example.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.data.local.AdminDao
import com.example.data.local.AdminEntity
import com.example.data.local.AimsDatabase
import com.example.data.local.BookingDao
import com.example.data.local.BookingEntity
import com.example.data.local.BookingStatus
import com.example.data.local.StudentDao
import com.example.data.local.StudentEntity
import com.example.data.local.VenueSpace
import com.example.data.session.PortalRole
import com.example.data.session.SessionManager
import com.example.data.session.UserSession
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class AimsRepository(
    private val studentDao: StudentDao,
    private val adminDao: AdminDao,
    private val bookingDao: BookingDao,
    private val sessionManager: SessionManager
) {
    val sessionFlow: Flow<UserSession> = sessionManager.sessionFlow

    suspend fun initializeDatabase() {
        AimsDatabase.ensureDefaultAdminSeeded(adminDao)
    }

    fun observeStudent(studentNo: String): Flow<StudentEntity?> {
        return if (studentNo.isBlank()) flowOf(null) else studentDao.observeByStudentNo(studentNo)
    }

    fun observeBookingsForStudent(studentNo: String): Flow<List<BookingEntity>> {
        return if (studentNo.isBlank()) flowOf(emptyList()) else bookingDao.observeBookingsForStudent(studentNo)
    }

    fun observeAllBookings(): Flow<List<BookingEntity>> = bookingDao.observeAllBookings()

    suspend fun verifyActiveSession(session: UserSession): ActiveAccount? {
        if (!session.isAuthenticated) return null
        initializeDatabase()
        return when (session.role) {
            PortalRole.STUDENT -> {
                val student = studentDao.getByStudentNo(session.accountId)
                if (student != null) ActiveAccount.Student(student) else null
            }
            PortalRole.ADMIN -> {
                val admin = adminDao.getByUsername(session.accountId)
                if (admin != null) ActiveAccount.Admin(admin) else null
            }
            PortalRole.NONE -> null
        }
    }

    suspend fun registerStudent(
        studentNoRaw: String,
        fullNameRaw: String,
        departmentRaw: String,
        yearLevelRaw: String,
        contactNumberRaw: String,
        password: String
    ): Result<StudentEntity> {
        val studentNo = studentNoRaw.trim().uppercase()
        val fullName = fullNameRaw.trim()
        val department = departmentRaw.trim()
        val yearLevel = yearLevelRaw.trim()
        val contactNumber = contactNumberRaw.trim()

        if (!STUDENT_NO_REGEX.matches(studentNo)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid Student No. (4–20 letters, numbers, or hyphens, e.g. 2023-01482).")
            )
        }
        if (fullName.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (department.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select or enter your department/course."))
        }
        if (yearLevel.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select your year level."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        if (studentDao.existsByStudentNo(studentNo)) {
            return Result.failure(
                IllegalStateException("Student No. $studentNo is already registered. Please sign in instead.")
            )
        }

        val hashed = PasswordHasher.hashPassword(password)
        val student = StudentEntity(
            studentNo = studentNo,
            fullName = fullName,
            department = department,
            yearLevel = yearLevel,
            contactNumber = contactNumber,
            passwordHash = hashed.hashBase64,
            passwordSalt = hashed.saltBase64
        )

        return try {
            studentDao.insertStudent(student)
            sessionManager.saveStudentSession(student.studentNo)
            Result.success(student)
        } catch (_: SQLiteConstraintException) {
            Result.failure(
                IllegalStateException("Student No. $studentNo is already registered.")
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Registration failed."))
        }
    }

    suspend fun loginStudent(studentNoRaw: String, password: String): Result<StudentEntity> {
        val studentNo = studentNoRaw.trim().uppercase()
        if (studentNo.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both your Student No. and password."))
        }
        val student = studentDao.getByStudentNo(studentNo)
            ?: return Result.failure(IllegalArgumentException("No student account found for Student No. $studentNo."))

        val valid = PasswordHasher.verifyPassword(password, student.passwordHash, student.passwordSalt)
        if (!valid) {
            return Result.failure(IllegalArgumentException("Incorrect password for Student No. $studentNo."))
        }

        sessionManager.saveStudentSession(student.studentNo)
        return Result.success(student)
    }

    suspend fun loginAdmin(usernameRaw: String, password: String): Result<AdminEntity> {
        initializeDatabase()
        val username = usernameRaw.trim().lowercase()
        if (username.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter coordinator username and password."))
        }
        val admin = adminDao.getByUsername(username)
            ?: return Result.failure(IllegalArgumentException("Invalid coordinator credentials."))

        val valid = PasswordHasher.verifyPassword(password, admin.passwordHash, admin.passwordSalt)
        if (!valid) {
            return Result.failure(IllegalArgumentException("Incorrect coordinator password."))
        }

        sessionManager.saveAdminSession(admin.username)
        return Result.success(admin)
    }

    suspend fun performAutoAdminLogin(): Result<AdminEntity> {
        return loginAdmin(
            usernameRaw = AimsDatabase.DEFAULT_ADMIN_USERNAME,
            password = AimsDatabase.DEFAULT_ADMIN_PASSWORD
        )
    }

    suspend fun setAdminAutoLoginEnabled(enabled: Boolean) {
        sessionManager.setAdminAutoLoginEnabled(enabled)
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    suspend fun createBooking(
        student: StudentEntity,
        eventTitleRaw: String,
        organizationRaw: String,
        venue: VenueSpace,
        eventDateIso: String,
        startTimeMinutes: Int,
        endTimeMinutes: Int,
        guestCount: Int,
        setupNotesRaw: String
    ): Result<Long> {
        val eventTitle = eventTitleRaw.trim()
        val organization = organizationRaw.trim()
        val setupNotes = setupNotesRaw.trim()

        if (eventTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter an event title (at least 3 characters)."))
        }
        if (organization.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter the organizing club, class, or office."))
        }
        if (eventDateIso.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select a reservation date."))
        }
        if (endTimeMinutes <= startTimeMinutes) {
            return Result.failure(IllegalArgumentException("End time must be later than start time."))
        }
        if (endTimeMinutes - startTimeMinutes < 30) {
            return Result.failure(IllegalArgumentException("Minimum booking duration is 30 minutes."))
        }
        if (guestCount !in 10..450) {
            return Result.failure(IllegalArgumentException("Expected guest count must be between 10 and 450."))
        }

        // Check approved bookings on the same date for schedule conflicts
        val approvedOnDay = bookingDao.getApprovedBookingsOnDate(eventDateIso)
        val conflict = approvedOnDay.firstOrNull { existing ->
            val venueConflict = existing.venue == VenueSpace.COMBINED_DECK.displayName ||
                venue == VenueSpace.COMBINED_DECK ||
                existing.venue == venue.displayName
            val timeOverlap = startTimeMinutes < existing.endTimeMinutes && endTimeMinutes > existing.startTimeMinutes
            venueConflict && timeOverlap
        }
        if (conflict != null) {
            return Result.failure(
                IllegalStateException(
                    "Schedule conflict with approved event \"${conflict.eventTitle}\" on $eventDateIso."
                )
            )
        }

        val booking = BookingEntity(
            studentNo = student.studentNo,
            studentName = student.fullName,
            studentDepartment = student.department,
            studentYearLevel = student.yearLevel,
            eventTitle = eventTitle,
            organizationOrCourse = organization,
            venue = venue.displayName,
            eventDateIso = eventDateIso,
            startTimeMinutes = startTimeMinutes,
            endTimeMinutes = endTimeMinutes,
            guestCount = guestCount,
            setupNotes = setupNotes,
            status = BookingStatus.PENDING.name
        )

        return try {
            val id = bookingDao.insertBooking(booking)
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to submit reservation."))
        }
    }

    suspend fun reviewBooking(
        bookingId: Long,
        newStatus: BookingStatus,
        coordinatorNote: String,
        adminUsername: String
    ): Result<Unit> {
        return try {
            bookingDao.updateBookingStatus(
                bookingId = bookingId,
                status = newStatus.name,
                note = coordinatorNote.trim(),
                reviewedBy = adminUsername,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to update booking."))
        }
    }

    suspend fun cancelPendingBooking(bookingId: Long, studentNo: String): Result<Unit> {
        val deleted = bookingDao.deletePendingBooking(bookingId, studentNo)
        return if (deleted > 0) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Only pending reservations can be cancelled."))
        }
    }

    companion object {
        private val STUDENT_NO_REGEX = Regex("^[A-Z0-9\\-]{4,20}$")
    }
}

sealed interface ActiveAccount {
    data class Student(val student: StudentEntity) : ActiveAccount
    data class Admin(val admin: AdminEntity) : ActiveAccount
}
