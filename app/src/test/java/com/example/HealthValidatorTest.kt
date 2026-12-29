package com.example

import com.example.data.model.GlucoseUnit
import com.example.domain.HealthValidator
import com.example.domain.ValidationError
import com.example.domain.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthValidatorTest {

    private val now = 1_750_000_000_000L

    @Test
    fun `valid glucose in mg_dL passes and stores canonical value`() {
        val result = HealthValidator.validateGlucose("115", GlucoseUnit.MG_DL, now, now)
        assertTrue(result is ValidationResult.Valid)
        val valid = (result as ValidationResult.Valid).data
        assertEquals(115.0, valid.originalValue, 0.001)
        assertEquals(115.0, valid.canonicalMgDl, 0.001)
        assertEquals(GlucoseUnit.MG_DL, valid.unit)
    }

    @Test
    fun `valid glucose in mmol_L with Arabic numerals passes`() {
        val result = HealthValidator.validateGlucose("٦٫٥", GlucoseUnit.MMOL_L, now, now)
        assertTrue(result is ValidationResult.Valid)
        val valid = (result as ValidationResult.Valid).data
        assertEquals(6.5, valid.originalValue, 0.001)
        assertEquals(6.5 * 18.0182, valid.canonicalMgDl, 0.05)
    }

    @Test
    fun `blank and out of range glucose fail clearly`() {
        val blank = HealthValidator.validateGlucose("", GlucoseUnit.MG_DL, now, now)
        assertTrue((blank as ValidationResult.Invalid).errors.contains(ValidationError.GLUCOSE_REQUIRED))

        val tooLow = HealthValidator.validateGlucose("10", GlucoseUnit.MG_DL, now, now)
        assertTrue((tooLow as ValidationResult.Invalid).errors.contains(ValidationError.GLUCOSE_OUT_OF_RANGE))

        val tooHighMmol = HealthValidator.validateGlucose("45.0", GlucoseUnit.MMOL_L, now, now)
        assertTrue((tooHighMmol as ValidationResult.Invalid).errors.contains(ValidationError.GLUCOSE_OUT_OF_RANGE))
    }

    @Test
    fun `future timestamp is rejected`() {
        val future = now + 60 * 60 * 1000L
        val result = HealthValidator.validateGlucose("100", GlucoseUnit.MG_DL, future, now)
        assertTrue((result as ValidationResult.Invalid).errors.contains(ValidationError.FUTURE_TIMESTAMP))
    }

    @Test
    fun `valid blood pressure passes`() {
        val result = HealthValidator.validateBloodPressure("120", "80", "72", now, now)
        assertTrue(result is ValidationResult.Valid)
        val valid = (result as ValidationResult.Valid).data
        assertEquals(120, valid.systolic)
        assertEquals(80, valid.diastolic)
        assertEquals(72, valid.pulse)
    }

    @Test
    fun `systolic less than or equal to diastolic is rejected`() {
        val equal = HealthValidator.validateBloodPressure("90", "90", "70", now, now)
        assertTrue(
            (equal as ValidationResult.Invalid).errors.contains(
                ValidationError.SYSTOLIC_NOT_GREATER_THAN_DIASTOLIC
            )
        )

        val reversed = HealthValidator.validateBloodPressure("80", "120", "70", now, now)
        assertTrue(
            (reversed as ValidationResult.Invalid).errors.contains(
                ValidationError.SYSTOLIC_NOT_GREATER_THAN_DIASTOLIC
            )
        )
    }

    @Test
    fun `out of range pulse and pressure are rejected`() {
        val invalid = HealthValidator.validateBloodPressure("300", "20", "15", now, now)
        val errors = (invalid as ValidationResult.Invalid).errors
        assertTrue(errors.contains(ValidationError.SYSTOLIC_OUT_OF_RANGE))
        assertTrue(errors.contains(ValidationError.DIASTOLIC_OUT_OF_RANGE))
        assertTrue(errors.contains(ValidationError.PULSE_OUT_OF_RANGE))
    }

    @Test
    fun `profile validation accepts valid data and rejects impossible values`() {
        val valid = HealthValidator.validateProfile("أحمد", "62", "172", "78.5")
        assertTrue(valid is ValidationResult.Valid)

        val invalid = HealthValidator.validateProfile("x".repeat(65), "150", "20", "500")
        val errors = (invalid as ValidationResult.Invalid).errors
        assertTrue(errors.contains(ValidationError.NAME_TOO_LONG))
        assertTrue(errors.contains(ValidationError.AGE_INVALID))
        assertTrue(errors.contains(ValidationError.HEIGHT_INVALID))
        assertTrue(errors.contains(ValidationError.WEIGHT_INVALID))
    }
}
