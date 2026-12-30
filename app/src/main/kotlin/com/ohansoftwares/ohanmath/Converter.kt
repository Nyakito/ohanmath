package com.ohansoftwares.ohanmath

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohansoftwares.ohanmath.core.Format
import com.ohansoftwares.ohanmath.core.Group
import com.ohansoftwares.ohanmath.core.Measure
import com.ohansoftwares.ohanmath.core.Units
import java.math.BigDecimal

/**
 * The unit converter: two units of one group, and the number typed into one of them.
 * The other side follows as you type, so both directions are always on screen.
 */
class Converter(context: Context) {
    private val prefs = context.getSharedPreferences("units", Context.MODE_PRIVATE)

    var group by mutableStateOf(Units.group(prefs.getString("group", "Length") ?: "Length"))
        private set
    var top by mutableStateOf(saved("top", group.from))
        private set
    var bottom by mutableStateOf(saved("bottom", group.to))
        private set
    /** What was typed, in plain form (`−` for minus, `.` for the point). */
    var input by mutableStateOf(prefs.getString("input", "1") ?: "1")
        private set
    /** True when the typing goes into the bottom unit. */
    var typingBottom by mutableStateOf(prefs.getBoolean("typingBottom", false))
        private set

    private fun saved(key: String, fallback: Int): Measure =
        prefs.getString("${group.name}.$key", null)?.let { s -> group.units.firstOrNull { it.symbol == s } } ?: group.units[fallback]

    val from get() = if (typingBottom) bottom else top
    val to get() = if (typingBottom) top else bottom

    /** The answer, or null when there is none (0 L/100 km is no km/L at all). */
    val output: BigDecimal?
        get() = Units.convert(number(), from, to)

    private fun number(): BigDecimal = input.replace('−', '-').let { if (it.isEmpty() || it == "-" || it == "-0.") BigDecimal.ZERO else runCatching { BigDecimal(it) }.getOrDefault(BigDecimal.ZERO) }

    /** The answer as the calculator reads it, for "Use". */
    val outputPlain: String? get() = output?.let { Format.plain(it) }

    fun choose(g: Group) {
        if (g === group) return
        group = g
        top = saved("top", g.from); bottom = saved("bottom", g.to)
        input = "1"; typingBottom = false
        save()
    }

    fun setUnit(bottomSide: Boolean, m: Measure) {
        if (bottomSide) { if (m === top) top = bottom; bottom = m } else { if (m === bottom) bottom = top; top = m }
        save()
    }

    /** Tapping the other side carries on from its number, so nothing on screen jumps. */
    fun typeInto(bottomSide: Boolean) {
        if (bottomSide == typingBottom) return
        input = outputPlain?.takeIf { 'E' !in it } ?: "0"
        typingBottom = bottomSide
        save()
    }

    fun swap() {
        val t = top; top = bottom; bottom = t
        save()
    }

    fun digit(d: Char) {
        val digits = input.count { it.isDigit() }
        input = when {
            input == "0" -> d.toString()
            input == "−0" -> "−$d"
            digits >= 15 -> input
            else -> input + d
        }
        save()
    }

    fun dot() { if ('.' !in input) input = if (input.isEmpty() || input == "−") input + "0." else "$input."; save() }
    fun back() { input = input.dropLast(1).let { if (it == "−") "" else it }; save() }
    fun clear() { input = ""; save() }
    fun sign() { input = if (input.startsWith("−")) input.drop(1) else "−$input"; save() }

    private fun save() {
        prefs.edit().putString("group", group.name).putString("${group.name}.top", top.symbol).putString("${group.name}.bottom", bottom.symbol)
            .putString("input", input).putBoolean("typingBottom", typingBottom).apply()
    }
}
