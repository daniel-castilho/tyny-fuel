package com.danielcastilho.tinyfuel.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Parsing boundary for user-typed numbers (pure Kotlin, no Android).
 *
 * This is the **only** place [BigDecimal] is used: typed text in, integer minor units /
 * milliliters out. Both `,` and `.` decimal separators are accepted, as is the
 * thousand-separated form (`1.234,56`). Returns null for empty/invalid/sign-carrying input;
 * the validator turns null into the corresponding blocking error.
 */
object MoneyParser {

    // ISO 4217 subsets: zero-decimal and three-decimal currencies. Everything else defaults to 2.
    private val ZERO_DECIMAL_CURRENCIES = setOf("JPY", "KRW", "VND", "CLP")
    private val THREE_DECIMAL_CURRENCIES = setOf("BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND")

    /** Number of decimal places (minor-unit exponent) of an ISO 4217 [currencyCode]. */
    fun exponentFor(currencyCode: String): Int {
        val code = currencyCode.trim().uppercase()
        return when (code) {
            in ZERO_DECIMAL_CURRENCIES -> 0
            in THREE_DECIMAL_CURRENCIES -> 3
            else -> 2
        }
    }

    /**
     * Parses [text] into minor units of [currencyCode] using the currency's ISO 4217
     * exponent and HALF_UP rounding (e.g. CAD `"245,50"` -> 24550, JPY `"123.5"` -> 124).
     */
    fun parseToMinor(text: String, currencyCode: String): Long? {
        val exponent = exponentFor(currencyCode)
        val value = parseDecimal(text) ?: return null
        return try {
            value.setScale(exponent, RoundingMode.HALF_UP)
                .movePointRight(exponent)
                .longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }

    /** Parses [text] (liters, `,` or `.`) into milliliters (`"34,527"` -> 34527). */
    fun parseLitersToMilli(text: String): Long? {
        val value = parseDecimal(text) ?: return null
        return try {
            value.setScale(3, RoundingMode.HALF_UP)
                .movePointRight(3)
                .longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }

    private fun parseDecimal(text: String): BigDecimal? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        // No sign at the parse boundary: a typed '-' yields null and the validator blocks it.
        if (trimmed.any { it == '-' || it == '+' }) return null
        if (trimmed.any { !it.isDigit() && it != '.' && it != ',' }) return null
        val normalized = normalizeSeparators(trimmed) ?: return null
        return try {
            BigDecimal(normalized)
        } catch (e: NumberFormatException) {
            null
        }
    }

    /**
     * Deterministic separator handling:
     * - both '.' and ',' present: the last one is the decimal separator, the other is removed
     *   (`1.234,56` -> `1234.56`, `1,234.56` -> `1234.56`);
     * - only ',': it is the decimal separator (at most one);
     * - only '.': a single one is decimal; with several, all but the last are thousand separators.
     */
    private fun normalizeSeparators(text: String): String? {
        val lastDot = text.lastIndexOf('.')
        val lastComma = text.lastIndexOf(',')
        return when {
            lastDot >= 0 && lastComma >= 0 -> {
                val decimalSeparator = if (lastDot > lastComma) '.' else ','
                val thousandSeparator = if (decimalSeparator == '.') ',' else '.'
                text.replace(thousandSeparator.toString(), "").replace(decimalSeparator, '.')
            }
            lastComma >= 0 -> {
                if (text.count { it == ',' } > 1) {
                    null
                } else {
                    text.replace(',', '.')
                }
            }
            lastDot >= 0 -> {
                if (text.count { it == '.' } == 1) {
                    text
                } else {
                    val decimalIndex = text.lastIndexOf('.')
                    text.substring(0, decimalIndex).replace(".", "") + text.substring(decimalIndex)
                }
            }
            else -> text
        }
    }
}
