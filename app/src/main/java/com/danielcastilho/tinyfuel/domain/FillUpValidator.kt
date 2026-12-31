package com.danielcastilho.tinyfuel.domain

import java.math.BigDecimal
import java.math.MathContext

/**
 * Parsed form values fed to [FillUpValidator]. Numeric fields are nullable because the form
 * may be partially filled: null means "empty/invalid at the parse boundary" and is a
 * blocking error (VAL-01/03/04), never a crash.
 */
data class FillUpDraft(
    val odometerKm: Int?,
    val amountMinor: Long?,
    val currencyCode: String = CurrencyCodes.CAD,
    val litersMilli: Long?,
    val filledAtMillis: Long?,
    val isFullTank: Boolean = true,
)

/**
 * Everything the validator needs from history/clock, computed by the caller.
 * In edit mode, [maxOdometerKmExcludingId] must exclude the record being edited (VAL-02),
 * while [lastOdometerKm]/[lastFilledAtMillis] describe the most recent fill-up overall.
 */
data class FillUpValidationContext(
    val maxOdometerKmExcludingId: Int?,
    val lastOdometerKm: Int?,
    val lastFilledAtMillis: Long?,
    val nowMillis: Long,
)

enum class FillUpField {
    ODOMETER_KM,
    AMOUNT,
    LITERS,
    PRICE_PER_LITER,
    FILLED_AT,
}

/** A single validation finding. [code] is the stable rule ID (`VAL-01`..`VAL-12`). */
data class ValidationIssue(
    val code: String,
    val field: FillUpField,
)

/**
 * Two-pass result: [blockingErrors] must be shown first (field highlighted, focus on the
 * first); [warnings] are confirmations and are only meaningful when [blockingErrors] is
 * empty — the validator therefore returns no warnings alongside blocking errors.
 * Photo/GPS are never part of validation: they can never block saving.
 */
data class ValidationResult(
    val blockingErrors: List<ValidationIssue>,
    val warnings: List<ValidationIssue>,
) {
    val isValid: Boolean
        get() = blockingErrors.isEmpty()
}

/** Named thresholds for VAL-05..VAL-12 (no magic numbers in the rules below). */
object ValidationLimits {
    const val FUTURE_SKEW_MILLIS: Long = 5L * 60L * 1000L
    const val LARGE_ODOMETER_JUMP_KM = 1_500
    const val LARGE_AMOUNT_MAJOR_UNITS = 5_000L
    const val MAX_LITERS_MILLI = 250_000L
    const val MIN_PLAUSIBLE_LITERS_MILLI = 5_000L
    val MIN_PRICE_PER_LITER_MAJOR = BigDecimal("0.50")
    val MAX_PRICE_PER_LITER_MAJOR = BigDecimal("5.00")
}

/**
 * Pure-Kotlin validator (no Android, no I/O, deterministic given [FillUpValidationContext]).
 * Rule IDs are stable and cited by test names — see docs/testing-playbook.md.
 */
object FillUpValidator {

    fun validate(draft: FillUpDraft, context: FillUpValidationContext): ValidationResult {
        val blocking = mutableListOf<ValidationIssue>()

        // VAL-01: odometer empty or <= 0.
        val km = draft.odometerKm
        if (km == null || km <= 0) {
            blocking += ValidationIssue("VAL-01", FillUpField.ODOMETER_KM)
        } else {
            // VAL-02: odometer below the greatest already-registered value (excluding self on edit).
            val maxKm = context.maxOdometerKmExcludingId
            if (maxKm != null && km < maxKm) {
                blocking += ValidationIssue("VAL-02", FillUpField.ODOMETER_KM)
            }
        }

        // VAL-03: amount empty or <= 0.
        val amountMinor = draft.amountMinor
        if (amountMinor == null || amountMinor <= 0L) {
            blocking += ValidationIssue("VAL-03", FillUpField.AMOUNT)
        }

        // VAL-04: liters empty or <= 0.
        val litersMilli = draft.litersMilli
        if (litersMilli == null || litersMilli <= 0L) {
            blocking += ValidationIssue("VAL-04", FillUpField.LITERS)
        }

        // VAL-05: missing, or more than FUTURE_SKEW_MILLIS ahead of now.
        val filledAt = draft.filledAtMillis
        if (filledAt == null || filledAt > context.nowMillis + ValidationLimits.FUTURE_SKEW_MILLIS) {
            blocking += ValidationIssue("VAL-05", FillUpField.FILLED_AT)
        }

        if (blocking.isNotEmpty()) {
            return ValidationResult(blockingErrors = blocking, warnings = emptyList())
        }

        // From here on, km/amountMinor/litersMilli/filledAt are non-null and positive.
        val validKm = checkNotNull(km)
        val validAmountMinor = checkNotNull(amountMinor)
        val validLitersMilli = checkNotNull(litersMilli)
        val validFilledAt = checkNotNull(filledAt)
        val warnings = mutableListOf<ValidationIssue>()
        val lastKm = context.lastOdometerKm
        val lastFilledAt = context.lastFilledAtMillis

        // VAL-06: odometer equal to the last registered value.
        if (lastKm != null && km == lastKm) {
            warnings += ValidationIssue("VAL-06", FillUpField.ODOMETER_KM)
        }

        // VAL-07: implausibly large jump since the last fill-up.
        if (lastKm != null && validKm > lastKm + ValidationLimits.LARGE_ODOMETER_JUMP_KM) {
            warnings += ValidationIssue("VAL-07", FillUpField.ODOMETER_KM)
        }

        // VAL-08: amount above the large-amount threshold, in major units of its own currency.
        val exponent = MoneyParser.exponentFor(draft.currencyCode)
        val amountMajor = BigDecimal(validAmountMinor).movePointLeft(exponent)
        if (amountMajor.compareTo(BigDecimal(ValidationLimits.LARGE_AMOUNT_MAJOR_UNITS)) > 0) {
            warnings += ValidationIssue("VAL-08", FillUpField.AMOUNT)
        }

        // VAL-09: liters above the plausible maximum.
        if (validLitersMilli > ValidationLimits.MAX_LITERS_MILLI) {
            warnings += ValidationIssue("VAL-09", FillUpField.LITERS)
        }

        // VAL-10: liters below the plausible minimum (possible swap with price per liter).
        if (validLitersMilli < ValidationLimits.MIN_PLAUSIBLE_LITERS_MILLI) {
            warnings += ValidationIssue("VAL-10", FillUpField.LITERS)
        }

        // VAL-11: derived price per liter outside the plausible range for the currency.
        val pricePerLiter = amountMajor.divide(
            BigDecimal(validLitersMilli).movePointLeft(3),
            MathContext(10),
        )
        if (
            pricePerLiter.compareTo(ValidationLimits.MIN_PRICE_PER_LITER_MAJOR) < 0 ||
            pricePerLiter.compareTo(ValidationLimits.MAX_PRICE_PER_LITER_MAJOR) > 0
        ) {
            warnings += ValidationIssue("VAL-11", FillUpField.PRICE_PER_LITER)
        }

        // VAL-12: greater odometer, but dated before the last fill-up.
        if (
            lastKm != null && lastFilledAt != null &&
            validKm > lastKm && validFilledAt < lastFilledAt
        ) {
            warnings += ValidationIssue("VAL-12", FillUpField.FILLED_AT)
        }

        return ValidationResult(blockingErrors = emptyList(), warnings = warnings)
    }
}
