package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.GlucoseMeasurement
import kotlinx.coroutines.flow.Flow

@Dao
interface GlucoseDao {
    @Query("SELECT * FROM glucose_measurements ORDER BY timestamp DESC, id DESC")
    fun getAllMeasurements(): Flow<List<GlucoseMeasurement>>

    @Query("SELECT * FROM glucose_measurements ORDER BY timestamp DESC, id DESC LIMIT 1")
    fun getLatestMeasurement(): Flow<GlucoseMeasurement?>

    @Query("SELECT * FROM glucose_measurements WHERE measurementType = :type ORDER BY timestamp DESC, id DESC")
    fun getMeasurementsByType(type: String): Flow<List<GlucoseMeasurement>>

    @Query(
        "SELECT * FROM glucose_measurements " +
            "WHERE timestamp >= :startTimestamp AND timestamp <= :endTimestamp " +
            "ORDER BY timestamp DESC, id DESC"
    )
    fun getMeasurementsInRange(startTimestamp: Long, endTimestamp: Long): Flow<List<GlucoseMeasurement>>

    @Query("SELECT * FROM glucose_measurements WHERE id = :id LIMIT 1")
    suspend fun getMeasurementById(id: Long): GlucoseMeasurement?

    @Query("SELECT COUNT(*) FROM glucose_measurements")
    fun getCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: GlucoseMeasurement): Long

    @Update
    suspend fun update(measurement: GlucoseMeasurement): Int

    @Delete
    suspend fun delete(measurement: GlucoseMeasurement): Int

    @Query("DELETE FROM glucose_measurements WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
