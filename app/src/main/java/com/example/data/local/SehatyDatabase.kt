package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.BloodPressureDao
import com.example.data.local.dao.GlucoseDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.entities.BloodPressureMeasurement
import com.example.data.local.entities.GlucoseMeasurement
import com.example.data.local.entities.UserProfile

@Database(
    entities = [
        GlucoseMeasurement::class,
        BloodPressureMeasurement::class,
        UserProfile::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SehatyDatabase : RoomDatabase() {
    abstract fun glucoseDao(): GlucoseDao
    abstract fun bloodPressureDao(): BloodPressureDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        const val DATABASE_NAME = "sehaty_health_db"

        @Volatile
        private var instance: SehatyDatabase? = null

        fun getInstance(context: Context): SehatyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SehatyDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
        }
    }
}
