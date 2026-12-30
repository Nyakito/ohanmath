package com.ohansoftwares.ohanmath.core

import com.ohansoftwares.ohanmath.core.Calc.Tok
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Graphs of y = f(x). The expression is read once into a function of plain Doubles, fast enough
 * to draw a thousand points every frame while you pinch. Same keys and rules as the calculator,
 * with `x` as the variable and angles in radians, as graphs usually are.
 */
object Graph {
    /** The function, or the reason it can't be drawn. */
    sealed interface Compiled {
        class Ok(val f: (Double) -> Double) : Compiled
        class Err(val reason: String) : Compiled
    }

    fun compile(text: String): Compiled = try {
        val t = text.trim().removePrefix("y=").removePrefix("y =")
        if (t.isBlank()) throw CalcError("Type a function of x")
        val p = P(Calc.tokens(t, variable = true))
        val f = p.expression()
        if (p.i < p.t.size) throw CalcError("Check the expression")
        f(0.5) // fails early on anything structurally odd
        Compiled.Ok(f)
    } catch (e: CalcError) {
        Compiled.Err(e.message ?: "Check the expression")
    }

    private class P(val t: List<Tok>) {
        var i = 0
        fun peek() = t.getOrNull(i)
        fun eat(c: Char) = (peek() == Tok.Sym(c)).also { if (it) i++ }

        fun expression(): (Double) -> Double {
            var f = term()
            while (true) {
                val a = f
                f = when {
                    eat('+') -> term().let { b -> { x: Double -> a(x) + b(x) } }
                    eat('−') -> term().let { b -> { x: Double -> a(x) - b(x) } }
                    else -> return f
                }
            }
        }

        fun term(): (Double) -> Double {
            var f = unary()
            while (true) {
                val a = f
                f = when {
                    eat('×') -> unary().let { b -> { x: Double -> a(x) * b(x) } }
                    eat('÷') -> unary().let { b -> { x: Double -> a(x) / b(x) } }
                    starts() -> unary().let { b -> { x: Double -> a(x) * b(x) } } // 2x, 3sin(x), (x)(x)
                    else -> return f
                }
            }
        }

        fun starts() = when (peek()) { is Tok.Num, is Tok.Fn, Tok.X, Tok.Sym('(') -> true; else -> false }

        fun unary(): (Double) -> Double = when {
            eat('−') -> unary().let { a -> { x: Double -> -a(x) } }
            eat('+') -> unary()
            else -> power()
        }

        fun power(): (Double) -> Double {
            val a = postfix()
            if (!eat('^')) return a
            val b = unary()
            return { x -> pow(a(x), b(x)) }
        }

        fun postfix(): (Double) -> Double {
            var f = primary()
            while (true) {
                val a = f
                f = when {
                    eat('%') -> { x: Double -> a(x) / 100 }
                    eat('!') -> { x: Double -> gammaFactorial(a(x)) }
                    else -> return f
                }
            }
        }

        fun primary(): (Double) -> Double = when (val p = peek()) {
            is Tok.Num -> { i++; val v = p.v.toDouble(); { _: Double -> v } }
            Tok.X -> { i++; { x: Double -> x } }
            Tok.Sym('(') -> { i++; val f = expression(); if (!eat(')')) throw CalcError("Close the bracket"); f }
            is Tok.Fn -> {
                i++
                val a = expression()
                if (!eat(')')) throw CalcError("Close the bracket")
                val g: (Double) -> Double = when (p.name) {
                    "sin" -> Math::sin; "cos" -> Math::cos; "tan" -> Math::tan
                    "asin" -> Math::asin; "acos" -> Math::acos; "atan" -> Math::atan
                    "sinh" -> Math::sinh; "cosh" -> Math::cosh; "tanh" -> Math::tanh
                    "log" -> Math::log10; "ln" -> Math::log; "√" -> Math::sqrt
                    else -> throw CalcError("Unknown function")
                }
                { x: Double -> g(a(x)) }
            }
            Tok.Ans -> throw CalcError("Ans can't be graphed")
            else -> throw CalcError("Check the expression")
        }
    }

    /** Odd roots of negatives are real: (−8)^(1/3) is −2 on a graph. */
    private fun pow(b: Double, e: Double): Double {
        if (b >= 0 || e == floor(e)) return b.pow(e)
        val inv = 1 / e
        val n = Math.round(inv)
        return if (abs(inv - n) < 1e-9 && n % 2 != 0L) -(-b).pow(e) else Double.NaN
    }

    private fun gammaFactorial(v: Double): Double {
        if (v < 0 || v != floor(v) || v > 170) return Double.NaN
        var r = 1.0
        for (k in 2..v.toInt()) r *= k
        return r
    }

    /** A tidy step for grid lines, about [want] of them across [span]: 1, 2 or 5 times a power of ten. */
    fun step(span: Double, want: Int = 6): Double {
        val raw = span / want
        val mag = 10.0.pow(floor(log10(raw)))
        val n = raw / mag
        return mag * when { n < 1.5 -> 1.0; n < 3.5 -> 2.0; n < 7.5 -> 5.0; else -> 10.0 }
    }

    /** "0.5", "100", "−2", for axis labels. */
    fun label(v: Double): String {
        if (abs(v) < 1e-12) return "0"
        val s = if (abs(v) >= 1e5 || abs(v) < 1e-3) "%.1e".format(java.util.Locale.ROOT, v) else java.math.BigDecimal(v).round(java.math.MathContext(6)).stripTrailingZeros().toPlainString()
        return s.replace('-', '−')
    }
}
