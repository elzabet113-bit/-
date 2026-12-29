package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.BloodPressureMeasurement
import kotlinx.coroutines.flow.Flow

@Dao
interface BloodPressureDao {
    @Query("SELECT * FROM blood_pressure_measurements ORDER BY timestamp DESC, id DESC")
    fun getAllMeasurements(): Flow<List<BloodPressureMeasurement>>

    @Query("SELECT * FROM blood_pressure_measurements ORDER BY timestamp DESC, id DESC LIMIT 1")
    fun getLatestMeasurement(): Flow<BloodPressureMeasurement?>

    @Query(
        "SELECT * FROM blood_pressure_measurements " +
            "WHERE timestamp >= :startTimestamp AND timestamp <= :endTimestamp " +
            "ORDER BY timestamp DESC, id DESC"
    )
    fun getMeasurementsInRange(startTimestamp: Long, endTimestamp: Long): Flow<List<BloodPressureMeasurement>>

    @Query("SELECT * FROM blood_pressure_measurements WHERE id = :id LIMIT 1")
    suspend fun getMeasurementById(id: Long): BloodPressureMeasurement?

    @Query("SELECT COUNT(*) FROM blood_pressure_measurements")
    fun getCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: BloodPressureMeasurement): Long

    @Update
    suspend fun update(measurement: BloodPressureMeasurement): Int

    @Delete
    suspend fun delete(measurement: BloodPressureMeasurement): Int

    @Query("DELETE FROM blood_pressure_measurements WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
