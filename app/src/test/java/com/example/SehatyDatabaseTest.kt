package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SehatyDatabase
import com.example.data.local.entities.BloodPressureMeasurement
import com.example.data.local.entities.GlucoseMeasurement
import com.example.data.local.entities.UserProfile
import com.example.data.model.GlucoseMeasurementType
import com.example.data.model.GlucoseUnit
import com.example.data.repository.HealthRepository
import com.example.data.repository.UserProfileRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SehatyDatabaseTest {

    private lateinit var context: Context
    private lateinit var db: SehatyDatabase
    private lateinit var healthRepository: HealthRepository
    private lateinit var profileRepository: UserProfileRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SehatyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        healthRepository = HealthRepository(db.glucoseDao(), db.bloodPressureDao())
        profileRepository = UserProfileRepository(db.userProfileDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `glucose insert retrieve update delete work correctly`() = runTest {
        val insertedId = healthRepository.insertGlucose(
            GlucoseMeasurement(
                value = 110.0,
                originalValue = 110.0,
                unit = GlucoseUnit.MG_DL.code,
                measurementType = GlucoseMeasurementType.FASTING.code,
                timestamp = 1_000_000L,
                notes = "Morning"
            )
        )
        assertTrue(insertedId > 0L)

        val fetched = healthRepository.getGlucoseById(insertedId)
        assertNotNull(fetched)
        assertEquals(110.0, fetched!!.value, 0.001)
        assertEquals("Morning", fetched.notes)

        healthRepository.updateGlucose(
            fetched.copy(value = 125.0, originalValue = 125.0, notes = "Updated")
        )
        val afterUpdate = healthRepository.getGlucoseById(insertedId)
        assertEquals(125.0, afterUpdate!!.value, 0.001)
        assertEquals("Updated", afterUpdate.notes)

        healthRepository.deleteGlucose(afterUpdate)
        assertNull(healthRepository.getGlucoseById(insertedId))
        assertTrue(healthRepository.allGlucoseMeasurements.first().isEmpty())
    }

    @Test
    fun `glucose ordering newest first and contextual type filter`() = runTest {
        healthRepository.insertGlucose(
            GlucoseMeasurement(
                value = 95.0,
                originalValue = 95.0,
                unit = GlucoseUnit.MG_DL.code,
                measurementType = GlucoseMeasurementType.FASTING.code,
                timestamp = 1000L
            )
        )
        healthRepository.insertGlucose(
            GlucoseMeasurement(
                value = 140.0,
                originalValue = 140.0,
                unit = GlucoseUnit.MG_DL.code,
                measurementType = GlucoseMeasurementType.TWO_HOURS_AFTER_MEAL.code,
                timestamp = 3000L
            )
        )
        healthRepository.insertGlucose(
            GlucoseMeasurement(
                value = 102.0,
                originalValue = 102.0,
                unit = GlucoseUnit.MG_DL.code,
                measurementType = GlucoseMeasurementType.FASTING.code,
                timestamp = 2000L
            )
        )

        val all = healthRepository.allGlucoseMeasurements.first()
        assertEquals(listOf(3000L, 2000L, 1000L), all.map { it.timestamp })

        val fastingOnly = healthRepository.getGlucoseByType(GlucoseMeasurementType.FASTING).first()
        assertEquals(2, fastingOnly.size)
        assertEquals(listOf(2000L, 1000L), fastingOnly.map { it.timestamp })
    }

    @Test
    fun `blood pressure insert update delete work correctly`() = runTest {
        val id = healthRepository.insertBloodPressure(
            BloodPressureMeasurement(
                systolic = 118,
                diastolic = 76,
                pulse = 68,
                timestamp = 5000L,
                notes = "Seated"
            )
        )
        assertTrue(id > 0L)

        val fetched = healthRepository.getBloodPressureById(id)
        assertNotNull(fetched)
        assertEquals(118, fetched!!.systolic)
        assertEquals(76, fetched.diastolic)
        assertEquals(68, fetched.pulse)

        healthRepository.updateBloodPressure(fetched.copy(systolic = 122, pulse = 71))
        val updated = healthRepository.getBloodPressureById(id)
        assertEquals(122, updated!!.systolic)
        assertEquals(71, updated.pulse)

        healthRepository.deleteBloodPressure(updated)
        assertNull(healthRepository.getBloodPressureById(id))
    }

    @Test
    fun `database persists records across close and reopen`() = runTest {
        val dbName = "sehaty_persistence_test_db"
        context.deleteDatabase(dbName)

        val firstDb = Room.databaseBuilder(context, SehatyDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val insertedId = firstDb.glucoseDao().insert(
            GlucoseMeasurement(
                value = 108.1,
                originalValue = 6.0,
                unit = GlucoseUnit.MMOL_L.code,
                measurementType = GlucoseMeasurementType.FASTING.code,
                timestamp = 9000L,
                notes = "Saved before restart"
            )
        )
        firstDb.userProfileDao().upsert(
            UserProfile(name = "سارة", age = 54, height = 162.0, weight = 66.0)
        )
        firstDb.close()

        val reopenedDb = Room.databaseBuilder(context, SehatyDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val record = reopenedDb.glucoseDao().getMeasurementById(insertedId)
        assertNotNull(record)
        assertEquals(6.0, record!!.originalValue, 0.001)
        assertEquals(GlucoseUnit.MMOL_L.code, record.unit)
        assertEquals("Saved before restart", record.notes)

        val profile = reopenedDb.userProfileDao().getProfile()
        assertNotNull(profile)
        assertEquals("سارة", profile!!.name)
        assertEquals(54, profile.age)
        reopenedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `user profile upsert updates existing row`() = runTest {
        profileRepository.saveProfile(UserProfile(name = "خالد", age = 65))
        assertEquals("خالد", profileRepository.getProfile().name)

        profileRepository.saveProfile(UserProfile(name = "خالد علي", age = 66, weight = 80.0))
        val updated = profileRepository.getProfile()
        assertEquals("خالد علي", updated.name)
        assertEquals(66, updated.age)
        assertEquals(80.0, updated.weight!!, 0.001)
    }
}
