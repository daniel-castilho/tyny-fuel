package com.danielcastilho.tinyfuel.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * VAL-01..VAL-12 traceability: every rule has at least one happy-path and one
 * rejection/confirmation test here. See docs/testing-playbook.md.
 */
class FillUpValidatorTest {

    private val now = 1_800_000_000_000L
    private val lastFilledAt = now - 604_800_000L // 7 days ago

    private fun draft(
        km: Int? = 45_400,
        amountMinor: Long? = 6_120L, // CAD 61.20
        litersMilli: Long? = 36_000L, // 36 L -> price/L = CAD 1.70 (plausible)
        filledAt: Long? = now - 3_600_000L,
        currencyCode: String = CurrencyCodes.CAD,
    ) = FillUpDraft(
        odometerKm = km,
        amountMinor = amountMinor,
        currencyCode = currencyCode,
        litersMilli = litersMilli,
        filledAtMillis = filledAt,
    )

    private fun context(
        maxOdometerKmExcludingId: Int? = 45_000,
        lastOdometerKm: Int? = 45_000,
        lastFilledAtMillis: Long? = lastFilledAt,
    ) = FillUpValidationContext(
        maxOdometerKmExcludingId = maxOdometerKmExcludingId,
        lastOdometerKm = lastOdometerKm,
        lastFilledAtMillis = lastFilledAtMillis,
        nowMillis = now,
    )

    private fun blockingCodes(result: ValidationResult) = result.blockingErrors.map { it.code }
    private fun warningCodes(result: ValidationResult) = result.warnings.map { it.code }

    @Test
    fun `baseline valid draft has no blocking errors and no warnings`() {
        val result = FillUpValidator.validate(draft(), context())
        assertTrue(result.isValid)
        assertEquals(emptyList<String>(), blockingCodes(result))
        assertEquals(emptyList<String>(), warningCodes(result))
    }

    // --- Blocking rules ---

    @Test
    fun `VAL-01 blocks null odometer`() {
        val result = FillUpValidator.validate(draft(km = null), context())
        assertFalse(result.isValid)
        assertTrue("VAL-01" in blockingCodes(result))
    }

    @Test
    fun `VAL-01 blocks zero or negative odometer`() {
        assertTrue("VAL-01" in blockingCodes(FillUpValidator.validate(draft(km = 0), context())))
        assertTrue("VAL-01" in blockingCodes(FillUpValidator.validate(draft(km = -3), context())))
    }

    @Test
    fun `VAL-02 blocks odometer below the greatest registered value`() {
        val result = FillUpValidator.validate(draft(km = 44_999), context())
        assertTrue("VAL-02" in blockingCodes(result))
    }

    @Test
    fun `VAL-02 edit passes when the excluded self value is the greatest`() {
        // Editing the record that owns km=45_000: context excludes its own id from MAX.
        val result = FillUpValidator.validate(
            draft(km = 45_000),
            context(maxOdometerKmExcludingId = 44_000),
        )
        assertFalse("VAL-02" in blockingCodes(result))
        assertTrue(result.isValid)
    }

    @Test
    fun `VAL-03 blocks null or non-positive amount`() {
        assertTrue("VAL-03" in blockingCodes(FillUpValidator.validate(draft(amountMinor = null), context())))
        assertTrue("VAL-03" in blockingCodes(FillUpValidator.validate(draft(amountMinor = 0L), context())))
    }

    @Test
    fun `VAL-04 blocks null or non-positive liters`() {
        assertTrue("VAL-04" in blockingCodes(FillUpValidator.validate(draft(litersMilli = null), context())))
        assertTrue("VAL-04" in blockingCodes(FillUpValidator.validate(draft(litersMilli = 0L), context())))
    }

    @Test
    fun `VAL-05 blocks a date beyond now plus the future skew`() {
        val tooFuture = now + ValidationLimits.FUTURE_SKEW_MILLIS + 1L
        val result = FillUpValidator.validate(draft(filledAt = tooFuture), context())
        assertTrue("VAL-05" in blockingCodes(result))
    }

    @Test
    fun `VAL-05 accepts a date exactly at now plus the future skew`() {
        val atLimit = now + ValidationLimits.FUTURE_SKEW_MILLIS
        val result = FillUpValidator.validate(draft(filledAt = atLimit), context())
        assertFalse("VAL-05" in blockingCodes(result))
    }

    @Test
    fun `blocking errors suppress every warning`() {
        val result = FillUpValidator.validate(draft(km = null, litersMilli = 300_000L), context())
        assertFalse(result.isValid)
        assertEquals(emptyList<ValidationIssue>(), result.warnings)
    }

    // --- Confirmation rules (warnings) ---

    @Test
    fun `VAL-06 warns when odometer equals the last registered value`() {
        val result = FillUpValidator.validate(draft(km = 45_000), context())
        assertTrue(result.isValid)
        assertTrue("VAL-06" in warningCodes(result))
    }

    @Test
    fun `VAL-07 warns on a jump greater than 1500 km`() {
        val result = FillUpValidator.validate(draft(km = 45_000 + 1_600), context())
        assertTrue("VAL-07" in warningCodes(result))
    }

    @Test
    fun `VAL-08 warns above 5000 major units of the amount currency`() {
        val result = FillUpValidator.validate(draft(amountMinor = 500_100L), context())
        assertTrue("VAL-08" in warningCodes(result))
    }

    @Test
    fun `VAL-08 accepts exactly 5000 major units`() {
        val result = FillUpValidator.validate(draft(amountMinor = 500_000L), context())
        assertFalse("VAL-08" in warningCodes(result))
    }

    @Test
    fun `VAL-09 warns above 250 liters`() {
        val result = FillUpValidator.validate(draft(litersMilli = 251_000L), context())
        assertTrue("VAL-09" in warningCodes(result))
    }

    @Test
    fun `VAL-10 warns below 5 liters`() {
        val result = FillUpValidator.validate(draft(litersMilli = 4_999L), context())
        assertTrue("VAL-10" in warningCodes(result))
    }

    @Test
    fun `VAL-10 accepts exactly 5 liters`() {
        val result = FillUpValidator.validate(draft(litersMilli = 5_000L), context())
        assertFalse("VAL-10" in warningCodes(result))
    }

    @Test
    fun `VAL-11 warns when price per liter is above the plausible range`() {
        // CAD 100.00 over 10 L = CAD 10.00/L.
        val result = FillUpValidator.validate(draft(amountMinor = 10_000L, litersMilli = 10_000L), context())
        assertTrue("VAL-11" in warningCodes(result))
    }

    @Test
    fun `VAL-11 warns when price per liter is below the plausible range`() {
        // CAD 10.00 over 100 L = CAD 0.10/L.
        val result = FillUpValidator.validate(draft(amountMinor = 1_000L, litersMilli = 100_000L), context())
        assertTrue("VAL-11" in warningCodes(result))
    }

    @Test
    fun `VAL-11 accepts the exact range boundaries`() {
        // CAD 180.00 / 36 L = CAD 5.00/L (upper boundary); CAD 18.00 / 36 L = CAD 0.50/L (lower).
        val upper = FillUpValidator.validate(draft(amountMinor = 18_000L), context())
        val lower = FillUpValidator.validate(draft(amountMinor = 1_800L), context())
        assertFalse("VAL-11" in warningCodes(upper))
        assertFalse("VAL-11" in warningCodes(lower))
    }

    @Test
    fun `VAL-12 warns when a greater odometer is dated before the last fill-up`() {
        val result = FillUpValidator.validate(draft(filledAt = lastFilledAt - 1L), context())
        assertTrue("VAL-12" in warningCodes(result))
    }
}
