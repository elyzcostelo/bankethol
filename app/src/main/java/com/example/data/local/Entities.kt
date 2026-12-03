package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BookingStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    DECLINED("Declined")
}

enum class VenueSpace(val displayName: String, val capacityLabel: String) {
    BANQUET_MAIN("AIMS Banquet Hall — Main Hall", "Up to 280 guests"),
    FIFTH_DECK("5th Deck Terrace & Sky Lounge", "Up to 180 guests"),
    COMBINED_DECK("Full Banquet Hall + 5th Deck", "Up to 450 guests")
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey
    val studentNo: String,
    val fullName: String,
    val department: String,
    val yearLevel: String,
    val contactNumber: String,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "admins")
data class AdminEntity(
    @PrimaryKey
    val username: String,
    val displayName: String,
    val roleTitle: String,
    val passwordHash: String,
    val passwordSalt: String
)

@Entity(
    tableName = "bookings",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["studentNo"],
            childColumns = ["studentNo"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["studentNo"]), Index(value = ["eventDateIso"])]
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val studentNo: String,
    val studentName: String,
    val studentDepartment: String,
    val studentYearLevel: String,
    val eventTitle: String,
    val organizationOrCourse: String,
    val venue: String,
    val eventDateIso: String,       // YYYY-MM-DD
    val startTimeMinutes: Int,      // Minutes from midnight (0..1439)
    val endTimeMinutes: Int,        // Minutes from midnight (0..1439)
    val guestCount: Int,
    val setupNotes: String,
    val status: String = BookingStatus.PENDING.name,
    val coordinatorNote: String = "",
    val reviewedBy: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
