package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity)

    @Query("SELECT * FROM students WHERE studentNo = :studentNo LIMIT 1")
    suspend fun getByStudentNo(studentNo: String): StudentEntity?

    @Query("SELECT * FROM students WHERE studentNo = :studentNo LIMIT 1")
    fun observeByStudentNo(studentNo: String): Flow<StudentEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM students WHERE studentNo = :studentNo)")
    suspend fun existsByStudentNo(studentNo: String): Boolean
}

@Dao
interface AdminDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmin(admin: AdminEntity)

    @Query("SELECT * FROM admins WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): AdminEntity?
}

@Dao
interface BookingDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBooking(booking: BookingEntity): Long

    @Query("SELECT * FROM bookings ORDER BY eventDateIso ASC, startTimeMinutes ASC")
    fun observeAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE studentNo = :studentNo ORDER BY createdAtEpochMs DESC")
    fun observeBookingsForStudent(studentNo: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE eventDateIso = :dateIso AND status = 'APPROVED' ORDER BY startTimeMinutes ASC")
    suspend fun getApprovedBookingsOnDate(dateIso: String): List<BookingEntity>

    @Query(
        "UPDATE bookings SET status = :status, coordinatorNote = :note, reviewedBy = :reviewedBy, updatedAtEpochMs = :updatedAt " +
            "WHERE id = :bookingId"
    )
    suspend fun updateBookingStatus(
        bookingId: Long,
        status: String,
        note: String,
        reviewedBy: String,
        updatedAt: Long
    )

    @Query("DELETE FROM bookings WHERE id = :bookingId AND studentNo = :studentNo AND status = 'PENDING'")
    suspend fun deletePendingBooking(bookingId: Long, studentNo: String): Int
}
