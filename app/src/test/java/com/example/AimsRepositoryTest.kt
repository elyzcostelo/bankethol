package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AimsDatabase
import com.example.data.local.BookingStatus
import com.example.data.local.VenueSpace
import com.example.data.repository.AimsRepository
import com.example.data.session.PortalRole
import com.example.data.session.SessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AimsRepositoryTest {

    private lateinit var database: AimsDatabase
    private lateinit var repository: AimsRepository
    private lateinit var sessionManager: SessionManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AimsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionManager = SessionManager(context)
        repository = AimsRepository(
            studentDao = database.studentDao(),
            adminDao = database.adminDao(),
            bookingDao = database.bookingDao(),
            sessionManager = sessionManager
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `student registration enforces unique studentNo and persists hashed password and session`() = runTest {
        val first = repository.registerStudent(
            studentNoRaw = "2023-01482",
            fullNameRaw = "Juan Dela Cruz",
            departmentRaw = "BS Marine Transportation",
            yearLevelRaw = "3rd Year",
            contactNumberRaw = "09171234567",
            password = "securePass123"
        )
        assertTrue(first.isSuccess)
        val student = first.getOrThrow()
        assertEquals("2023-01482", student.studentNo)
        assertFalse(student.passwordHash.contains("securePass123"))

        // Duplicate studentNo must fail
        val duplicate = repository.registerStudent(
            studentNoRaw = "2023-01482",
            fullNameRaw = "Another Student",
            departmentRaw = "BS Marine Engineering",
            yearLevelRaw = "2nd Year",
            contactNumberRaw = "",
            password = "otherPassword"
        )
        assertTrue(duplicate.isFailure)

        // Session persisted
        val session = sessionManager.sessionFlow.first()
        assertEquals(PortalRole.STUDENT, session.role)
        assertEquals("2023-01482", session.accountId)

        // Wrong password fails login
        val badLogin = repository.loginStudent("2023-01482", "wrongPass")
        assertTrue(badLogin.isFailure)

        // Correct password succeeds
        val goodLogin = repository.loginStudent("2023-01482", "securePass123")
        assertTrue(goodLogin.isSuccess)
    }

    @Test
    fun `admin auto login with default credentials and booking approval flow`() = runTest {
        val adminLogin = repository.performAutoAdminLogin()
        assertTrue(adminLogin.isSuccess)
        assertEquals("admin", adminLogin.getOrThrow().username)

        val badAdmin = repository.loginAdmin("admin", "wrong")
        assertTrue(badAdmin.isFailure)

        val student = repository.registerStudent(
            studentNoRaw = "2024-00911",
            fullNameRaw = "Maria Santos",
            departmentRaw = "BS Cruise Ship Management",
            yearLevelRaw = "4th Year",
            contactNumberRaw = "",
            password = "password99"
        ).getOrThrow()

        // Invalid time range fails
        val invalidTime = repository.createBooking(
            student = student,
            eventTitleRaw = "Maritime Gala",
            organizationRaw = "AIMS Council",
            venue = VenueSpace.FIFTH_DECK,
            eventDateIso = "2027-03-15",
            startTimeMinutes = 14 * 60,
            endTimeMinutes = 13 * 60,
            guestCount = 120,
            setupNotesRaw = "Stage and sound"
        )
        assertTrue(invalidTime.isFailure)

        val createdId = repository.createBooking(
            student = student,
            eventTitleRaw = "Maritime Gala",
            organizationRaw = "AIMS Council",
            venue = VenueSpace.FIFTH_DECK,
            eventDateIso = "2027-03-15",
            startTimeMinutes = 17 * 60,
            endTimeMinutes = 21 * 60,
            guestCount = 120,
            setupNotesRaw = "Stage and sound"
        ).getOrThrow()

        val review = repository.reviewBooking(
            bookingId = createdId,
            newStatus = BookingStatus.APPROVED,
            coordinatorNote = "Approved for 5th Deck.",
            adminUsername = "admin"
        )
        assertTrue(review.isSuccess)

        val approved = database.bookingDao().getApprovedBookingsOnDate("2027-03-15")
        assertEquals(1, approved.size)
        assertEquals("Maritime Gala", approved.first().eventTitle)
    }
}
