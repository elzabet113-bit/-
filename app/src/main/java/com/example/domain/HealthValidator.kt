package com.example.domain

import com.example.data.model.GlucoseUnit

enum class ValidationError {
    GLUCOSE_REQUIRED,
    GLUCOSE_INVALID_NUMBER,
    GLUCOSE_OUT_OF_RANGE,
    SYSTOLIC_REQUIRED,
    SYSTOLIC_INVALID_NUMBER,
    SYSTOLIC_OUT_OF_RANGE,
    DIASTOLIC_REQUIRED,
    DIASTOLIC_INVALID_NUMBER,
    DIASTOLIC_OUT_OF_RANGE,
    SYSTOLIC_NOT_GREATER_THAN_DIASTOLIC,
    PULSE_REQUIRED,
    PULSE_INVALID_NUMBER,
    PULSE_OUT_OF_RANGE,
    AGE_INVALID,
    HEIGHT_INVALID,
    WEIGHT_INVALID,
    NAME_TOO_LONG,
    FUTURE_TIMESTAMP
}

sealed class ValidationResult<out T> {
    data class Valid<T>(val data: T) : ValidationResult<T>()
    data class Invalid(val errors: List<ValidationError>) : ValidationResult<Nothing>()
}

data class ValidatedGlucoseInput(
    val originalValue: Double,
    val canonicalMgDl: Double,
    val unit: GlucoseUnit
)

data class ValidatedBloodPressureInput(
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int
)

data class ValidatedProfileInput(
    val name: String,
    val age: Int?,
    val height: Double?,
    val weight: Double?
)

/**
 * Input sanity validator ensuring only physically plausible values are saved.
 * Never diagnoses medical conditions or defines personalized treatment targets.
 */
object HealthValidator {
    const val MIN_GLUCOSE_MG_DL = 20.0
    const val MAX_GLUCOSE_MG_DL = 600.0
    const val MIN_GLUCOSE_MMOL_L = 1.1
    const val MAX_GLUCOSE_MMOL_L = 33.3

    const val MIN_SYSTOLIC = 50
    const val MAX_SYSTOLIC = 260
    const val MIN_DIASTOLIC = 30
    const val MAX_DIASTOLIC = 160
    const val MIN_PULSE = 30
    const val MAX_PULSE = 240

    const val MIN_AGE = 1
    const val MAX_AGE = 120
    const val MIN_HEIGHT_CM = 50.0
    const val MAX_HEIGHT_CM = 250.0
    const val MIN_WEIGHT_KG = 10.0
    const val MAX_WEIGHT_KG = 350.0
    const val MAX_NAME_LENGTH = 60
    const val MAX_FUTURE_TOLERANCE_MS = 5 * 60 * 1000L

    fun normalizeDecimalInput(raw: String): String =
        raw.trim()
            .replace('٫', '.')
            .replace(',', '.')
            .map { ch ->
                when (ch) {
                    in '٠'..'٩' -> ('0' + (ch - '٠'))
                    in '۰'..'۹' -> ('0' + (ch - '۰'))
                    else -> ch
                }
            }
            .joinToString("")

    fun validateGlucose(
        rawValue: String,
        unit: GlucoseUnit,
        timestamp: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): ValidationResult<ValidatedGlucoseInput> {
        val errors = mutableListOf<ValidationError>()
        val normalized = normalizeDecimalInput(rawValue)

        var parsedValue: Double? = null
        if (normalized.isBlank()) {
            errors.add(ValidationError.GLUCOSE_REQUIRED)
        } else {
            val number = normalized.toDoubleOrNull()
            if (number == null || !number.isFinite()) {
                errors.add(ValidationError.GLUCOSE_INVALID_NUMBER)
            } else {
                val (min, max) = when (unit) {
                    GlucoseUnit.MG_DL -> MIN_GLUCOSE_MG_DL to MAX_GLUCOSE_MG_DL
                    GlucoseUnit.MMOL_L -> MIN_GLUCOSE_MMOL_L to MAX_GLUCOSE_MMOL_L
                }
                if (number < min || number > max) {
                    errors.add(ValidationError.GLUCOSE_OUT_OF_RANGE)
                } else {
                    parsedValue = number
                }
            }
        }

        if (timestamp > nowMillis + MAX_FUTURE_TOLERANCE_MS) {
            errors.add(ValidationError.FUTURE_TIMESTAMP)
        }

        return if (errors.isEmpty() && parsedValue != null) {
            ValidationResult.Valid(
                ValidatedGlucoseInput(
                    originalValue = parsedValue,
                    canonicalMgDl = GlucoseConverter.toMgDl(parsedValue, unit),
                    unit = unit
                )
            )
        } else {
            ValidationResult.Invalid(errors)
        }
    }

    fun validateBloodPressure(
        rawSystolic: String,
        rawDiastolic: String,
        rawPulse: String,
        timestamp: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): ValidationResult<ValidatedBloodPressureInput> {
        val errors = mutableListOf<ValidationError>()
        val normSys = normalizeDecimalInput(rawSystolic)
        val normDia = normalizeDecimalInput(rawDiastolic)
        val normPulse = normalizeDecimalInput(rawPulse)

        var systolic: Int? = null
        if (normSys.isBlank()) {
            errors.add(ValidationError.SYSTOLIC_REQUIRED)
        } else {
            val parsed = normSys.toIntOrNull()
            if (parsed == null) {
                errors.add(ValidationError.SYSTOLIC_INVALID_NUMBER)
            } else if (parsed !in MIN_SYSTOLIC..MAX_SYSTOLIC) {
                errors.add(ValidationError.SYSTOLIC_OUT_OF_RANGE)
            } else {
                systolic = parsed
            }
        }

        var diastolic: Int? = null
        if (normDia.isBlank()) {
            errors.add(ValidationError.DIASTOLIC_REQUIRED)
        } else {
            val parsed = normDia.toIntOrNull()
            if (parsed == null) {
                errors.add(ValidationError.DIASTOLIC_INVALID_NUMBER)
            } else if (parsed !in MIN_DIASTOLIC..MAX_DIASTOLIC) {
                errors.add(ValidationError.DIASTOLIC_OUT_OF_RANGE)
            } else {
                diastolic = parsed
            }
        }

        if (systolic != null && diastolic != null && systolic <= diastolic) {
            errors.add(ValidationError.SYSTOLIC_NOT_GREATER_THAN_DIASTOLIC)
        }

        var pulse: Int? = null
        if (normPulse.isBlank()) {
            errors.add(ValidationError.PULSE_REQUIRED)
        } else {
            val parsed = normPulse.toIntOrNull()
            if (parsed == null) {
                errors.add(ValidationError.PULSE_INVALID_NUMBER)
            } else if (parsed !in MIN_PULSE..MAX_PULSE) {
                errors.add(ValidationError.PULSE_OUT_OF_RANGE)
            } else {
                pulse = parsed
            }
        }

        if (timestamp > nowMillis + MAX_FUTURE_TOLERANCE_MS) {
            errors.add(ValidationError.FUTURE_TIMESTAMP)
        }

        return if (errors.isEmpty() && systolic != null && diastolic != null && pulse != null) {
            ValidationResult.Valid(
                ValidatedBloodPressureInput(
                    systolic = systolic,
                    diastolic = diastolic,
                    pulse = pulse
                )
            )
        } else {
            ValidationResult.Invalid(errors)
        }
    }

    fun validateProfile(
        rawName: String,
        rawAge: String,
        rawHeight: String,
        rawWeight: String
    ): ValidationResult<ValidatedProfileInput> {
        val errors = mutableListOf<ValidationError>()
        val name = rawName.trim()
        if (name.length > MAX_NAME_LENGTH) {
            errors.add(ValidationError.NAME_TOO_LONG)
        }

        val normAge = normalizeDecimalInput(rawAge)
        val age: Int? = if (normAge.isBlank()) {
            null
        } else {
            val parsed = normAge.toIntOrNull()
            if (parsed == null || parsed !in MIN_AGE..MAX_AGE) {
                errors.add(ValidationError.AGE_INVALID)
                null
            } else parsed
        }

        val normHeight = normalizeDecimalInput(rawHeight)
        val height: Double? = if (normHeight.isBlank()) {
            null
        } else {
            val parsed = normHeight.toDoubleOrNull()
            if (parsed == null || !parsed.isFinite() || parsed !in MIN_HEIGHT_CM..MAX_HEIGHT_CM) {
                errors.add(ValidationError.HEIGHT_INVALID)
                null
            } else parsed
        }

        val normWeight = normalizeDecimalInput(rawWeight)
        val weight: Double? = if (normWeight.isBlank()) {
            null
        } else {
            val parsed = normWeight.toDoubleOrNull()
            if (parsed == null || !parsed.isFinite() || parsed !in MIN_WEIGHT_KG..MAX_WEIGHT_KG) {
                errors.add(ValidationError.WEIGHT_INVALID)
                null
            } else parsed
        }

        return if (errors.isEmpty()) {
            ValidationResult.Valid(
                ValidatedProfileInput(
                    name = name,
                    age = age,
                    height = height,
                    weight = weight
                )
            )
        } else {
            ValidationResult.Invalid(errors)
        }
    }
}
