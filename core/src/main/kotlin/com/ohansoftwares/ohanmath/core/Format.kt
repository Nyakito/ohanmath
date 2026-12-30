package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** How numbers look on this phone: the grouping and decimal marks of its language. */
data class Marks(val group: Char = ',', val decimal: Char = '.')

object Format {
    const val DIGITS = 12

    /**
     * A number for the result line: at most [DIGITS] significant digits, no float noise,
     * grouped, and in E notation when it is very large or very small.
     */
    fun result(v: BigDecimal, marks: Marks = Marks()): String = group(plain(v), marks)

    /** The same number without grouping, in the form [Calc] reads back (`−` for minus). */
    fun plain(v: BigDecimal): String {
        if (v.signum() == 0) return "0"
        val r = v.round(MathContext(DIGITS, RoundingMode.HALF_EVEN)).stripTrailingZeros()
        val exp = r.precision() - r.scale() - 1
        val s = if (exp >= DIGITS || exp < -7) {
            val m = r.movePointLeft(exp).round(MathContext(9, RoundingMode.HALF_EVEN)).stripTrailingZeros().toPlainString()
            "${m}E$exp"
        } else r.toPlainString()
        return s.replace('-', '−')
    }

    /** Groups the whole part of every number in an expression: `12345×6` → `12,345×6`. */
    fun group(expr: String, marks: Marks = Marks()): String {
        val out = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isDigit()) {
                val start = i
                while (i < expr.length && expr[i].isDigit()) i++
                val whole = expr.substring(start, i)
                // Digits after a decimal point or an exponent are not grouped.
                val afterPoint = start > 0 && (expr[start - 1] == '.' || expr[start - 1] == 'E' || (start > 1 && expr[start - 1] == '−' && expr[start - 2] == 'E'))
                out.append(if (afterPoint) whole else groupDigits(whole, marks.group))
                continue
            }
            out.append(if (c == '.') marks.decimal else c)
            i++
        }
        return out.toString()
    }

    private fun groupDigits(d: String, g: Char): String {
        if (d.length <= 3) return d
        val sb = StringBuilder()
        val first = d.length % 3
        if (first > 0) sb.append(d, 0, first)
        var k = first
        while (k < d.length) {
            if (sb.isNotEmpty()) sb.append(g)
            sb.append(d, k, k + 3)
            k += 3
        }
        return sb.toString()
    }
}
