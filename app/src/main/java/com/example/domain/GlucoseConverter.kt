package com.example.domain

import com.example.data.model.GlucoseUnit
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Standard blood glucose conversion between mg/dL and mmol/L.
 * Molecular weight of glucose is 180.156 g/mol, giving factor ~18.0182.
 */
object GlucoseConverter {
    const val MG_DL_PER_MMOL_L = 18.0182

    fun toMgDl(value: Double, fromUnit: GlucoseUnit): Double = when (fromUnit) {
        GlucoseUnit.MG_DL -> value
        GlucoseUnit.MMOL_L -> value * MG_DL_PER_MMOL_L
    }

    fun fromMgDl(canonicalMgDl: Double, toUnit: GlucoseUnit): Double = when (toUnit) {
        GlucoseUnit.MG_DL -> canonicalMgDl
        GlucoseUnit.MMOL_L -> canonicalMgDl / MG_DL_PER_MMOL_L
    }

    fun convert(value: Double, fromUnit: GlucoseUnit, toUnit: GlucoseUnit): Double {
        if (fromUnit == toUnit) return value
        val mgDl = toMgDl(value, fromUnit)
        return fromMgDl(mgDl, toUnit)
    }

    /**
     * Rounds canonical mg/dL to nearest whole number for display,
     * and mmol/L to one decimal place for clinical meter readability.
     */
    fun formatValue(valueInTargetUnit: Double, unit: GlucoseUnit): String = when (unit) {
        GlucoseUnit.MG_DL -> valueInTargetUnit.roundToInt().toString()
        GlucoseUnit.MMOL_L -> String.format(Locale.US, "%.1f", valueInTargetUnit)
    }

    fun formatCanonical(canonicalMgDl: Double, displayUnit: GlucoseUnit): String =
        formatValue(fromMgDl(canonicalMgDl, displayUnit), displayUnit)

    fun formatInput(value: Double, unit: GlucoseUnit): String = when (unit) {
        GlucoseUnit.MG_DL -> {
            val rounded = value.roundToInt()
            if (kotlin.math.abs(value - rounded) < 0.05) rounded.toString()
            else String.format(Locale.US, "%.1f", value)
        }
        GlucoseUnit.MMOL_L -> String.format(Locale.US, "%.1f", value)
    }
}
