package com.example.data.repository

import com.example.data.local.dao.BloodPressureDao
import com.example.data.local.dao.GlucoseDao
import com.example.data.local.entities.BloodPressureMeasurement
import com.example.data.local.entities.GlucoseMeasurement
import com.example.data.model.GlucoseMeasurementType
import kotlinx.coroutines.flow.Flow

class HealthRepository(
    private val glucoseDao: GlucoseDao,
    private val bloodPressureDao: BloodPressureDao
) {
    val allGlucoseMeasurements: Flow<List<GlucoseMeasurement>> = glucoseDao.getAllMeasurements()
    val latestGlucoseMeasurement: Flow<GlucoseMeasurement?> = glucoseDao.getLatestMeasurement()
    val glucoseCount: Flow<Int> = glucoseDao.getCount()

    val allBloodPressureMeasurements: Flow<List<BloodPressureMeasurement>> =
        bloodPressureDao.getAllMeasurements()
    val latestBloodPressureMeasurement: Flow<BloodPressureMeasurement?> =
        bloodPressureDao.getLatestMeasurement()
    val bloodPressureCount: Flow<Int> = bloodPressureDao.getCount()

    fun getGlucoseByType(type: GlucoseMeasurementType): Flow<List<GlucoseMeasurement>> =
        glucoseDao.getMeasurementsByType(type.code)

    suspend fun getGlucoseById(id: Long): GlucoseMeasurement? =
        glucoseDao.getMeasurementById(id)

    suspend fun insertGlucose(measurement: GlucoseMeasurement): Long {
        val now = System.currentTimeMillis()
        return glucoseDao.insert(
            measurement.copy(
                notes = measurement.notes.trim(),
                createdAt = if (measurement.createdAt > 0L) measurement.createdAt else now,
                updatedAt = now
            )
        )
    }

    suspend fun updateGlucose(measurement: GlucoseMeasurement): Int {
        return glucoseDao.update(
            measurement.copy(
                notes = measurement.notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGlucose(measurement: GlucoseMeasurement): Int =
        glucoseDao.delete(measurement)

    suspend fun deleteGlucoseById(id: Long): Int =
        glucoseDao.deleteById(id)

    suspend fun getBloodPressureById(id: Long): BloodPressureMeasurement? =
        bloodPressureDao.getMeasurementById(id)

    suspend fun insertBloodPressure(measurement: BloodPressureMeasurement): Long {
        val now = System.currentTimeMillis()
        return bloodPressureDao.insert(
            measurement.copy(
                notes = measurement.notes.trim(),
                createdAt = if (measurement.createdAt > 0L) measurement.createdAt else now,
                updatedAt = now
            )
        )
    }

    suspend fun updateBloodPressure(measurement: BloodPressureMeasurement): Int {
        return bloodPressureDao.update(
            measurement.copy(
                notes = measurement.notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBloodPressure(measurement: BloodPressureMeasurement): Int =
        bloodPressureDao.delete(measurement)

    suspend fun deleteBloodPressureById(id: Long): Int =
        bloodPressureDao.deleteById(id)
}
