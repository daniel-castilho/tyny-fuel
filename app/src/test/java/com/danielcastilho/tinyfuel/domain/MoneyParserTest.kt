package com.danielcastilho.tinyfuel.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyParserTest {

    @Test
    fun `exponentFor follows ISO 4217`() {
        assertEquals(2, MoneyParser.exponentFor("CAD"))
        assertEquals(2, MoneyParser.exponentFor("USD"))
        assertEquals(2, MoneyParser.exponentFor("BRL"))
        assertEquals(0, MoneyParser.exponentFor("JPY"))
        assertEquals(0, MoneyParser.exponentFor("KRW"))
        assertEquals(3, MoneyParser.exponentFor("KWD"))
        assertEquals(2, MoneyParser.exponentFor("cad")) // case-insensitive
    }

    @Test
    fun `parseToMinor accepts comma and dot decimal separators`() {
        assertEquals(24_550L, MoneyParser.parseToMinor("245,50", "CAD"))
        assertEquals(24_550L, MoneyParser.parseToMinor("245.50", "CAD"))
        assertEquals(24_550L, MoneyParser.parseToMinor(" 245,5 ", "CAD"))
    }

    @Test
    fun `parseToMinor accepts thousand separators`() {
        assertEquals(123_456L, MoneyParser.parseToMinor("1.234,56", "CAD"))
        assertEquals(123_456L, MoneyParser.parseToMinor("1,234.56", "CAD"))
    }

    @Test
    fun `parseToMinor uses the currency exponent with HALF_UP rounding`() {
        assertEquals(124L, MoneyParser.parseToMinor("123.5", "JPY")) // 0 decimals, .5 rounds up
        assertEquals(123L, MoneyParser.parseToMinor("123.4", "JPY"))
        assertEquals(1_234L, MoneyParser.parseToMinor("1.234", "KWD")) // 3 decimals
        assertEquals(1_235L, MoneyParser.parseToMinor("1.2345", "KWD"))
    }

    @Test
    fun `parseToMinor rejects empty, non-numeric and signed input`() {
        assertNull(MoneyParser.parseToMinor("", "CAD"))
        assertNull(MoneyParser.parseToMinor("   ", "CAD"))
        assertNull(MoneyParser.parseToMinor("abc", "CAD"))
        assertNull(MoneyParser.parseToMinor("-10,00", "CAD"))
        assertNull(MoneyParser.parseToMinor(".", "CAD"))
    }

    @Test
    fun `parseLitersToMilli accepts comma and dot and rounds to milliliters`() {
        assertEquals(34_527L, MoneyParser.parseLitersToMilli("34,527"))
        assertEquals(34_527L, MoneyParser.parseLitersToMilli("34.527"))
        assertEquals(34_500L, MoneyParser.parseLitersToMilli("34.5"))
        assertEquals(34_568L, MoneyParser.parseLitersToMilli("34.5678")) // HALF_UP at the 3rd decimal
        assertEquals(45_000L, MoneyParser.parseLitersToMilli("45"))
    }

    @Test
    fun `parseLitersToMilli rejects empty, non-numeric and signed input`() {
        assertNull(MoneyParser.parseLitersToMilli(""))
        assertNull(MoneyParser.parseLitersToMilli("12a"))
        assertNull(MoneyParser.parseLitersToMilli("-1.5"))
    }
}
