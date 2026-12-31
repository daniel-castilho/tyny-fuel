package com.danielcastilho.tinyfuel.domain

import java.math.BigDecimal
import java.math.MathContext

/** ISO 4217 currency codes used as defaults. */
object CurrencyCodes {
    const val CAD = "CAD"
}

/**
 * One fuel fill-up (domain model, pure Kotlin).
 *
 * Money is stored as [amountMinor] (minor units of [currencyCode]) with **no conversion on
 * entry** — see docs/data-model-decisions.md §2 and ADR-0002. Liters are stored as
 * [litersMilli] (milliliters). Photo/GPS are nullable by design: absence is a valid state.
 * Derived values (price per liter etc.) are computed, never stored.
 */
data class FillUp(
    val id: Long = 0L,
    val odometerKm: Int,
    val amountMinor: Long,
    val currencyCode: String = CurrencyCodes.CAD,
    val litersMilli: Long,
    val filledAtMillis: Long,
    val isFullTank: Boolean = true,
    val photoMediaId: Long? = null,
    val photoDisplayName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAccuracyM: Float? = null,
    val locationCapturedAtMillis: Long? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    /**
     * Derived price per liter in **major** currency units (e.g. CAD 1.70),
     * or null when [litersMilli] is not positive.
     */
    fun pricePerLiterMajor(): BigDecimal? {
        if (litersMilli <= 0L) return null
        val exponent = MoneyParser.exponentFor(currencyCode)
        val amountMajor = BigDecimal(amountMinor).movePointLeft(exponent)
        val liters = BigDecimal(litersMilli).movePointLeft(3)
        return amountMajor.divide(liters, MathContext(10))
    }
}
