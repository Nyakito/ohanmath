package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private val MC = MathContext(34, RoundingMode.HALF_EVEN)
private val HUNDRED = BigDecimal(100)
private fun BigDecimal.pct() = divide(HUNDRED, MC)
private fun BigDecimal.money() = setScale(2, RoundingMode.HALF_UP)

/** A bill shared out: the tip, the total, and what each person pays. */
data class Split(val tip: BigDecimal, val total: BigDecimal, val each: BigDecimal, val roundedTotal: BigDecimal)

object Money {
    /** [roundUp]: each pays a whole number, the extra going to the tip. */
    fun split(bill: BigDecimal, tipPercent: BigDecimal, people: Int, roundUp: Boolean = false): Split {
        val n = people.coerceAtLeast(1)
        val tip = bill.multiply(tipPercent.pct(), MC)
        val total = bill.add(tip, MC)
        val each = total.divide(BigDecimal(n), MC)
        if (!roundUp) return Split(tip.money(), total.money(), each.money(), total.money())
        val whole = each.setScale(0, RoundingMode.CEILING)
        val newTotal = whole.multiply(BigDecimal(n))
        return Split(newTotal.subtract(bill).money(), newTotal.money(), whole.money(), newTotal.money())
    }

    /** What you save and what you pay. */
    fun discount(price: BigDecimal, percent: BigDecimal): Pair<BigDecimal, BigDecimal> {
        val off = price.multiply(percent.pct(), MC)
        return off.money() to price.subtract(off, MC).money()
    }

    /** Net, tax and gross. With [included], [amount] already has the tax in it. */
    fun vat(amount: BigDecimal, rate: BigDecimal, included: Boolean): Triple<BigDecimal, BigDecimal, BigDecimal> {
        val r = rate.pct()
        return if (included) {
            val net = amount.divide(BigDecimal.ONE.add(r), MC)
            Triple(net.money(), amount.subtract(net, MC).money(), amount.money())
        } else {
            val tax = amount.multiply(r, MC)
            Triple(amount.money(), tax.money(), amount.add(tax, MC).money())
        }
    }

    /** A loan paid back monthly: the payment, everything paid, and the interest in it. */
    fun loan(amount: BigDecimal, yearlyPercent: BigDecimal, months: Int): Triple<BigDecimal, BigDecimal, BigDecimal>? {
        if (months <= 0 || amount.signum() <= 0) return null
        val r = yearlyPercent.pct().divide(BigDecimal(12), MC)
        val pay = if (r.signum() == 0) amount.divide(BigDecimal(months), MC) else {
            // P·r / (1 − (1 + r)^−n)
            val grow = BigDecimal.ONE.add(r).pow(months, MC)
            amount.multiply(r, MC).multiply(grow, MC).divide(grow.subtract(BigDecimal.ONE), MC)
        }
        val total = pay.multiply(BigDecimal(months), MC)
        return Triple(pay.money(), total.money(), total.subtract(amount, MC).money())
    }

    /** "1,234.50", with the phone's marks. */
    fun text(v: BigDecimal, marks: Marks = Marks()): String = Format.result(v.money(), marks).let { s ->
        // Always two decimals for money: Format drops trailing zeros.
        val d = marks.decimal
        when {
            !s.contains(d) -> "$s${d}00"
            s.substringAfter(d).length == 1 -> "${s}0"
            else -> s
        }
    }
}

/** Days between dates, and dates plus days. */
object Dates {
    fun parse(s: String): LocalDate? = runCatching { LocalDate.parse(s.trim()) }.getOrNull()

    data class Between(val days: Long, val weeks: Long, val restDays: Long, val period: Period, val workdays: Long)

    fun between(a: LocalDate, b: LocalDate): Between {
        val (from, to) = if (b.isBefore(a)) b to a else a to b
        val days = ChronoUnit.DAYS.between(from, to)
        return Between(days, days / 7, days % 7, Period.between(from, to), workdays(from, to))
    }

    /** Monday to Friday from [from] up to, not including, [to]. */
    fun workdays(from: LocalDate, to: LocalDate): Long {
        val days = ChronoUnit.DAYS.between(from, to)
        val weeks = days / 7
        var n = weeks * 5
        var d = from.plusDays(weeks * 7)
        while (d.isBefore(to)) { if (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) n++; d = d.plusDays(1) }
        return n
    }

    /** "1 year, 2 months and 3 days". */
    fun words(p: Period): String {
        val bits = listOfNotNull(
            p.years.takeIf { it != 0 }?.let { if (abs(it) == 1) "1 year" else "$it years" },
            p.months.takeIf { it != 0 }?.let { if (abs(it) == 1) "1 month" else "$it months" },
            p.days.takeIf { it != 0 }?.let { if (abs(it) == 1) "1 day" else "$it days" },
        )
        return when (bits.size) { 0 -> "Same day"; 1 -> bits[0]; else -> bits.dropLast(1).joinToString(", ") + " and " + bits.last() }
    }
}

/**
 * Programmer mode: whole numbers in base 2, 8, 10 or 16, as 64-bit two's complement, with
 * C's operators and precedence: `~` and unary `−`, then `× ÷ %`, `+ −`, `<< >>`, `&`, `^` (xor), `|`.
 */
object Prog {
    class Bad(message: String) : Exception(message)

    fun evaluate(text: String, base: Int): Long {
        val p = P(text.replace(" ", "").uppercase(), base)
        val v = p.or()
        if (p.i < p.s.length) throw Bad("Check the expression")
        return v
    }

    fun show(v: Long, base: Int): String = when (base) {
        10 -> v.toString()
        16 -> java.lang.Long.toHexString(v).uppercase()
        8 -> java.lang.Long.toOctalString(v)
        2 -> java.lang.Long.toBinaryString(v).let { b -> b.padStart((b.length + 3) / 4 * 4, '0').chunked(4).joinToString(" ") }
        else -> v.toString(base)
    }

    fun digits(base: Int) = "0123456789ABCDEF".take(base)

    private class P(val s: String, val base: Int) {
        var i = 0
        fun eat(t: String) = s.startsWith(t, i).also { if (it) i += t.length }

        fun or(): Long { var v = xor(); while (eat("|")) v = v or xor(); return v }
        fun xor(): Long { var v = and(); while (eat("^")) v = v xor and(); return v }
        fun and(): Long { var v = shift(); while (eat("&")) v = v and shift(); return v }
        fun shift(): Long {
            var v = sum()
            while (true) v = when {
                eat("<<") -> v shl sum().toInt()
                eat(">>") -> v shr sum().toInt()
                else -> return v
            }
        }
        fun sum(): Long {
            var v = product()
            while (true) v = when {
                eat("+") -> v + product()
                eat("−") || eat("-") -> v - product()
                else -> return v
            }
        }
        fun product(): Long {
            var v = unary()
            while (true) v = when {
                eat("×") || eat("*") -> v * unary()
                eat("÷") || eat("/") -> unary().let { d -> if (d == 0L) throw Bad("Can't divide by 0") else v / d }
                eat("%") -> unary().let { d -> if (d == 0L) throw Bad("Can't divide by 0") else v % d }
                else -> return v
            }
        }
        fun unary(): Long = when {
            eat("~") -> unary().inv()
            eat("−") || eat("-") -> -unary()
            else -> atom()
        }
        fun atom(): Long {
            if (eat("(")) { val v = or(); if (!eat(")")) throw Bad("Close the bracket"); return v }
            val ok = digits(base)
            val start = i
            while (i < s.length && s[i] in ok) i++
            if (i == start) throw Bad(if (i < s.length && s[i] in "0123456789ABCDEF") "${s[i]} isn't a base-$base digit" else "Check the expression")
            return runCatching { java.lang.Long.parseUnsignedLong(s.substring(start, i), base) }.getOrElse { throw Bad("Too big for 64 bits") }
        }
    }
}
