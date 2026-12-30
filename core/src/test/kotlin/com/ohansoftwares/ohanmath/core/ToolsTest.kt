package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import java.time.LocalDate
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ToolsTest {
    private fun d(s: String) = BigDecimal(s)

    @Test
    fun tipAndSplit() {
        val s = Money.split(d("84.50"), d("15"), 3)
        assertEquals(d("12.68"), s.tip)
        assertEquals(d("97.18"), s.total)
        assertEquals(d("32.39"), s.each)
        val r = Money.split(d("84.50"), d("15"), 3, roundUp = true)
        assertEquals(d("33.00"), r.each)
        assertEquals(d("99.00"), r.total)
        assertEquals(d("14.50"), r.tip)
    }

    @Test
    fun discountAndVat() {
        assertEquals(d("15.00") to d("45.00"), Money.discount(d("60"), d("25")))
        assertEquals(Triple(d("100.00"), d("16.00"), d("116.00")), Money.vat(d("100"), d("16"), included = false))
        assertEquals(Triple(d("100.00"), d("16.00"), d("116.00")), Money.vat(d("116"), d("16"), included = true))
        assertEquals("1,234.50", Money.text(d("1234.5")))
        assertEquals("7.00", Money.text(d("7")))
    }

    @Test
    fun loans() {
        // 200,000 over 30 years at 6%: the textbook 1,199.10 a month.
        val (pay, total, interest) = Money.loan(d("200000"), d("6"), 360)!!
        assertEquals(d("1199.10"), pay)
        assertEquals(d("431676.38"), total)
        assertEquals(d("231676.38"), interest)
        assertEquals(d("100.00"), Money.loan(d("1200"), d("0"), 12)!!.first)
        assertEquals(null, Money.loan(d("1000"), d("5"), 0))
    }

    @Test
    fun dates() {
        val b = Dates.between(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 3, 1))
        assertEquals(61, b.days)
        assertEquals(8, b.weeks); assertEquals(5, b.restDays)
        assertEquals("2 months and 1 day", Dates.words(b.period))
        assertEquals(43, b.workdays)
        assertEquals(Dates.between(LocalDate.of(2027, 3, 1), LocalDate.of(2026, 12, 30)).days, 61)
        assertEquals("Same day", Dates.words(java.time.Period.ZERO))
        assertEquals(LocalDate.of(2024, 2, 29), Dates.parse(" 2024-02-29 "))
        assertEquals(null, Dates.parse("2023-02-29"))
    }

    @Test
    fun programmer() {
        assertEquals(255, Prog.evaluate("FF", 16))
        assertEquals(0x3C, Prog.evaluate("F0 >> 2", 16))
        // C precedence: the sum comes before the shift.
        assertEquals(24L, Prog.evaluate("1 + 2 << 3", 10))
        assertEquals(0b0110, Prog.evaluate("1100 ^ 1010", 2))
        assertEquals(8 or 1, Prog.evaluate("10 | 1", 8).toInt())
        assertEquals(-1, Prog.evaluate("~0", 10))
        assertEquals("FFFFFFFFFFFFFFFF", Prog.show(-1, 16))
        assertEquals("0001 0110", Prog.show(22, 2))
        assertEquals("26", Prog.show(22, 8))
        assertFailsWith<Prog.Bad> { Prog.evaluate("12", 2) }
        assertFailsWith<Prog.Bad> { Prog.evaluate("5 / 0", 10) }
        assertFailsWith<Prog.Bad> { Prog.evaluate("FFFFFFFFFFFFFFFFF", 16) }
        assertEquals(-1, Prog.evaluate("FFFFFFFFFFFFFFFF", 16))
    }

    @Test
    fun graphs() {
        val f = assertIs<Graph.Compiled.Ok>(Graph.compile("y = 2x^2 − 3x + 1")).f
        assertEquals(1.0, f(0.0)); assertEquals(0.0, f(1.0)); assertEquals(3.0, f(2.0))
        val s = assertIs<Graph.Compiled.Ok>(Graph.compile("sin(x)")).f
        assertTrue(abs(s(Math.PI / 2) - 1) < 1e-12)
        assertEquals(-2.0, assertIs<Graph.Compiled.Ok>(Graph.compile("x^(1÷3)")).f(-8.0), 1e-12)
        assertTrue(assertIs<Graph.Compiled.Ok>(Graph.compile("√(x)")).f(-1.0).isNaN())
        assertEquals(6.0, assertIs<Graph.Compiled.Ok>(Graph.compile("3!")).f(0.0))
        assertIs<Graph.Compiled.Err>(Graph.compile("2+"))
        assertIs<Graph.Compiled.Err>(Graph.compile(""))
        // Outside graphs, x is still a times sign.
        assertEquals(Answer.Ok(BigDecimal("6")), Calc.evaluate("2x3"))
        assertEquals(1.0, Graph.step(8.0)); assertEquals(0.2, Graph.step(1.0), 1e-12); assertEquals(50.0, Graph.step(400.0))
        assertEquals("0.5", Graph.label(0.5)); assertEquals("−2", Graph.label(-2.0)); assertEquals("0", Graph.label(1e-15))
    }
}
