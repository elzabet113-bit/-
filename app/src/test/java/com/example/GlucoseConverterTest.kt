package com.example

import com.example.data.model.GlucoseUnit
import com.example.domain.GlucoseConverter
import org.junit.Assert.assertEquals
import org.junit.Test

class GlucoseConverterTest {

    @Test
    fun `mg_dL to mmol_L converts accurately`() {
        val result = GlucoseConverter.convert(108.0, GlucoseUnit.MG_DL, GlucoseUnit.MMOL_L)
        assertEquals(6.0, result, 0.05)
        assertEquals("6.0", GlucoseConverter.formatValue(result, GlucoseUnit.MMOL_L))
    }

    @Test
    fun `mmol_L to mg_dL converts accurately`() {
        val result = GlucoseConverter.convert(5.5, GlucoseUnit.MMOL_L, GlucoseUnit.MG_DL)
        assertEquals(99.1, result, 0.1)
        assertEquals("99", GlucoseConverter.formatValue(result, GlucoseUnit.MG_DL))
    }

    @Test
    fun `same unit conversion preserves value`() {
        assertEquals(126.0, GlucoseConverter.convert(126.0, GlucoseUnit.MG_DL, GlucoseUnit.MG_DL), 0.0001)
        assertEquals(7.0, GlucoseConverter.convert(7.0, GlucoseUnit.MMOL_L, GlucoseUnit.MMOL_L), 0.0001)
    }

    @Test
    fun `round trip conversion stays consistent`() {
        val originalMgDl = 140.0
        val toMmol = GlucoseConverter.fromMgDl(originalMgDl, GlucoseUnit.MMOL_L)
        val backToMgDl = GlucoseConverter.toMgDl(toMmol, GlucoseUnit.MMOL_L)
        assertEquals(originalMgDl, backToMgDl, 0.01)
    }

    @Test
    fun `canonical formatting outputs target unit cleanly`() {
        assertEquals("100", GlucoseConverter.formatCanonical(100.0, GlucoseUnit.MG_DL))
        assertEquals("5.5", GlucoseConverter.formatCanonical(100.0, GlucoseUnit.MMOL_L))
    }
}
