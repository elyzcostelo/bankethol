package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.security.PasswordHasher

@Database(
    entities = [StudentEntity::class, AdminEntity::class, BookingEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AimsDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun adminDao(): AdminDao
    abstract fun bookingDao(): BookingDao

    companion object {
        const val DEFAULT_ADMIN_USERNAME = "admin"
        const val DEFAULT_ADMIN_PASSWORD = "aims1993"

        @Volatile
        private var INSTANCE: AimsDatabase? = null

        fun getInstance(context: Context): AimsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AimsDatabase::class.java,
                    "aims_banquet_hall.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun ensureDefaultAdminSeeded(adminDao: AdminDao) {
            if (adminDao.getByUsername(DEFAULT_ADMIN_USERNAME) == null) {
                val hashed = PasswordHasher.hashPassword(DEFAULT_ADMIN_PASSWORD)
                adminDao.insertAdmin(
                    AdminEntity(
                        username = DEFAULT_ADMIN_USERNAME,
                        displayName = "Banquet Hall Coordinator",
                        roleTitle = "AIMS Events & Facilities Office",
                        passwordHash = hashed.hashBase64,
                        passwordSalt = hashed.saltBase64
                    )
                )
            }
        }
    }
}
