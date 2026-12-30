package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Why an expression has no answer, in words for the screen. */
class CalcError(message: String) : Exception(message)

sealed interface Answer {
    data class Ok(val value: BigDecimal) : Answer
    data class Err(val reason: String) : Answer
}

enum class Angle { DEG, RAD }

/**
 * Evaluates what is on the display. Arithmetic is exact decimal (so 0.1 + 0.2 is 0.3);
 * functions such as sin and log go through Double and are rounded back.
 *
 * Symbols: digits, `.`, `+ − × ÷ ^ % !`, brackets, `π`, `e`, and functions written with
 * their bracket, like `sin(`. A number may carry an exponent (`1.5E20`), as results do.
 *
 * Percent works like a shop till: `200 + 10%` is 220, `200 − 10%` is 180, `200 × 10%` is 20,
 * and `10%` alone is 0.1.
 */
object Calc {
    val MC = MathContext(34, RoundingMode.HALF_EVEN)

    val FUNCTIONS = listOf("asin", "acos", "atan", "sinh", "cosh", "tanh", "sin", "cos", "tan", "log", "ln", "√")

    fun evaluate(text: String, angle: Angle = Angle.DEG, ans: BigDecimal? = null): Answer = try {
        val p = Parser(tokens(text), angle, ans)
        val v = p.expression()
        if (!p.done) throw CalcError("Check the expression")
        Answer.Ok(v.value.round(MC))
    } catch (e: CalcError) {
        Answer.Err(e.message ?: "Error")
    } catch (e: ArithmeticException) {
        Answer.Err("Too big")
    }

    /**
     * The answer to show while typing: unclosed brackets are closed and a trailing operator
     * ignored. Null when there is nothing worth previewing, such as a lone number.
     */
    fun preview(text: String, angle: Angle = Angle.DEG, ans: BigDecimal? = null): Answer? {
        var t = text
        // Drop what is still waiting for a value: operators, open brackets and functions such as "sin(".
        while (true) {
            val f = FUNCTIONS.firstOrNull { t.endsWith("$it(") }
            t = when {
                f != null -> t.dropLast(f.length + 1)
                t.isNotEmpty() && t.last() in "+−×÷^(" -> t.dropLast(1)
                else -> break
            }
        }
        if (t.isEmpty()) return null
        val toks = try { tokens(t) } catch (e: CalcError) { return null }
        if (toks.none { it !is Tok.Num } ) return null
        if (toks.size == 2 && toks[0] == Tok.Sym('−') && toks[1] is Tok.Num) return null
        val open = toks.count { it == Tok.Sym('(') || it is Tok.Fn } - toks.count { it == Tok.Sym(')') }
        t += ")".repeat(open.coerceAtLeast(0))
        return evaluate(t, angle, ans).let { if (it is Answer.Err && it.reason == "Check the expression") null else it }
    }

    sealed interface Tok {
        data class Num(val v: BigDecimal) : Tok
        data class Sym(val c: Char) : Tok
        data class Fn(val name: String) : Tok // includes its "("
        data object Ans : Tok
        /** The graph's variable. */
        data object X : Tok
    }

    /** With [variable], `x` is the graph's variable instead of a times sign. */
    fun tokens(text: String, variable: Boolean = false): List<Tok> {
        val out = mutableListOf<Tok>()
        var i = 0
        val s = text.replace(" ", "").replace(",", "")
        while (i < s.length) {
            val c = s[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    if (i < s.length && s[i] == 'E') {
                        i++
                        if (i < s.length && (s[i] == '−' || s[i] == '-' || s[i] == '+')) i++
                        while (i < s.length && s[i].isDigit()) i++
                    }
                    val raw = s.substring(start, i).replace('−', '-')
                    if (raw.count { it == '.' } > 1 || raw == ".") throw CalcError("Check the number")
                    out += Tok.Num(BigDecimal(if (raw.startsWith(".")) "0$raw" else if (raw.endsWith(".")) raw.dropLast(1) else raw))
                    continue
                }
                c == 'π' -> out += Tok.Num(BigDecimal("3.141592653589793238462643383279503"))
                c == 'e' ->out += Tok.Num(BigDecimal("2.718281828459045235360287471352662"))
                s.startsWith("Ans", i) -> { out += Tok.Ans; i += 3; continue }
                variable && c == 'x' -> out += Tok.X
                else -> {
                    val f = FUNCTIONS.firstOrNull { s.startsWith("$it(", i) }
                    if (f != null) { out += Tok.Fn(f); i += f.length + 1; continue }
                    when (c) {
                        '-' -> out += Tok.Sym('−')
                        '*', 'x' -> out += Tok.Sym('×')
                        '/' -> out += Tok.Sym('÷')
                        in "+−×÷^%!()" -> out += Tok.Sym(c)
                        else -> throw CalcError("Check the expression")
                    }
                }
            }
            i++
        }
        return out
    }

    /** A value, and the number written before `%` when it came from a percent. */
    private class V(val value: BigDecimal, val percentOf: BigDecimal? = null)

    private class Parser(val t: List<Tok>, val angle: Angle, val ans: BigDecimal?) {
        var i = 0
        val done get() = i >= t.size
        fun peek() = t.getOrNull(i)
        fun eat(c: Char) = (peek() == Tok.Sym(c)).also { if (it) i++ }

        fun expression(): V {
            var left = term()
            while (true) {
                val op = when { eat('+') -> '+'; eat('−') -> '−'; else -> return V(left.value) }
                val r = term()
                val rv = r.percentOf?.let { left.value.multiply(it, MC).divide(HUNDRED, MC) } ?: r.value
                left = V(if (op == '+') left.value.add(rv, MC) else left.value.subtract(rv, MC))
            }
        }

        fun term(): V {
            var left = unary()
            while (true) {
                left = when {
                    eat('×') -> V(left.value.multiply(unary().value, MC))
                    eat('÷') -> {
                        val d = unary().value
                        if (d.signum() == 0) throw CalcError("Can't divide by 0")
                        V(left.value.divide(d, MC))
                    }
                    startsPrimary() -> V(left.value.multiply(unary().value, MC)) // 2π, 3(4), (1)(2)
                    else -> return left
                }
            }
        }

        fun startsPrimary() = when (val p = peek()) {
            is Tok.Num, is Tok.Fn, Tok.Ans -> true
            Tok.Sym('(') -> true
            else -> false
        }

        fun unary(): V = when {
            eat('−') -> unary().let { V(it.value.negate(), it.percentOf?.negate()) }
            eat('+') -> unary()
            else -> power()
        }

        fun power(): V {
            val base = postfix()
            if (!eat('^')) return base
            val ex = unary().value
            return V(pow(base.value, ex))
        }

        fun postfix(): V {
            var v = primary()
            while (true) {
                v = when {
                    eat('%') -> V(v.value.divide(HUNDRED, MC), v.value)
                    eat('!') -> V(factorial(v.value))
                    else -> return v
                }
            }
        }

        fun primary(): V {
            return when (val p = peek()) {
                is Tok.Num -> { i++; V(p.v) }
                Tok.Ans -> { i++; V(ans ?: BigDecimal.ZERO) }
                Tok.Sym('(') -> {
                    i++
                    val v = expression()
                    if (!eat(')')) throw CalcError("Close the bracket")
                    V(v.value)
                }
                is Tok.Fn -> {
                    i++
                    val x = expression().value
                    if (!eat(')')) throw CalcError("Close the bracket")
                    V(function(p.name, x))
                }
                else -> throw CalcError("Check the expression")
            }
        }

        fun function(name: String, x: BigDecimal): BigDecimal {
            val d = x.toDouble()
            val toRad = if (angle == Angle.DEG) Math.PI / 180 else 1.0
            val fromRad = if (angle == Angle.DEG) 180 / Math.PI else 1.0
            val r = when (name) {
                "sin" -> exactTrig(d, toRad) { Math.sin(it) }
                "cos" -> exactTrig(d, toRad) { Math.cos(it) }
                "tan" -> {
                    if (angle == Angle.DEG && Math.floorMod(Math.round(d), 180L) == 90L && d == Math.rint(d)) throw CalcError("tan is undefined here")
                    exactTrig(d, toRad) { Math.tan(it) }
                }
                "asin" -> { if (d < -1 || d > 1) throw CalcError("asin needs −1 to 1"); Math.asin(d) * fromRad }
                "acos" -> { if (d < -1 || d > 1) throw CalcError("acos needs −1 to 1"); Math.acos(d) * fromRad }
                "atan" -> Math.atan(d) * fromRad
                "sinh" -> Math.sinh(d)
                "cosh" -> Math.cosh(d)
                "tanh" -> Math.tanh(d)
                "log" -> { if (d <= 0) throw CalcError("log needs a positive number"); Math.log10(d) }
                "ln" -> { if (d <= 0) throw CalcError("ln needs a positive number"); Math.log(d) }
                "√" -> {
                    if (x.signum() < 0) throw CalcError("No square root of a negative")
                    return x.sqrt(MC)
                }
                else -> throw CalcError("Unknown function")
            }
            return fromDouble(r)
        }

        /** sin(180°) should be 0, not 1.2E−16: round answers that are within float noise. */
        inline fun exactTrig(d: Double, toRad: Double, f: (Double) -> Double): Double {
            val r = f(d * toRad)
            return if (Math.abs(r) < 1e-14) 0.0 else if (Math.abs(Math.abs(r) - 1) < 1e-14) Math.signum(r) else r
        }
    }

    private val HUNDRED = BigDecimal(100)

    fun pow(b: BigDecimal, e: BigDecimal): BigDecimal {
        val whole = e.stripTrailingZeros().scale() <= 0
        if (whole && e.abs() <= BigDecimal(9999)) {
            val n = e.toInt()
            if (b.signum() == 0 && n < 0) throw CalcError("Can't divide by 0")
            return if (n >= 0) b.pow(n, MC) else BigDecimal.ONE.divide(b.pow(-n, MC), MC)
        }
        if (b.signum() < 0) throw CalcError("No real answer")
        return fromDouble(Math.pow(b.toDouble(), e.toDouble()))
    }

    fun factorial(x: BigDecimal): BigDecimal {
        val n = try { x.intValueExact() } catch (e: ArithmeticException) { throw CalcError("! needs a whole number") }
        if (n < 0) throw CalcError("! needs a whole number")
        if (n > 3000) throw CalcError("Too big")
        var r = BigDecimal.ONE
        for (k in 2..n) r = r.multiply(BigDecimal(k), MC)
        return r
    }

    fun fromDouble(d: Double): BigDecimal {
        if (d.isNaN()) throw CalcError("No real answer")
        if (d.isInfinite()) throw CalcError("Too big")
        // 15 significant digits is what a Double can be trusted with.
        return BigDecimal(d).round(MathContext(15, RoundingMode.HALF_EVEN))
    }
}
