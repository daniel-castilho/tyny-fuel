package com.danielcastilho.tinyfuel.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class FillUpTest {

    @Test
    fun `pricePerLiterMajor is derived from minor units and milliliters`() {
        val fillUp = FillUp(
            odometerKm = 45_400,
            amountMinor = 6_120L, // CAD 61.20
            currencyCode = "CAD",
            litersMilli = 36_000L, // 36 L
            filledAtMillis = 1_800_000_000_000L,
        )
        // CAD 61.20 / 36 L = CAD 1.70/L
        assertEquals(0, BigDecimal("1.70").compareTo(fillUp.pricePerLiterMajor()))
    }

    @Test
    fun `pricePerLiterMajor is null when liters are not positive`() {
        val fillUp = FillUp(
            odometerKm = 45_400,
            amountMinor = 6_120L,
            litersMilli = 0L,
            filledAtMillis = 1_800_000_000_000L,
        )
        assertNull(fillUp.pricePerLiterMajor())
    }
}
