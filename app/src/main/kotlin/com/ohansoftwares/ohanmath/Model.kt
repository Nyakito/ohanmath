package com.ohansoftwares.ohanmath

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohansoftwares.ohanmath.core.Angle
import com.ohansoftwares.ohanmath.core.Answer
import com.ohansoftwares.ohanmath.core.Calc
import com.ohansoftwares.ohanmath.core.Entry
import com.ohansoftwares.ohanmath.core.Format
import com.ohansoftwares.ohanmath.core.History
import com.ohansoftwares.ohanmath.core.Key
import com.ohansoftwares.ohanmath.core.Line
import com.ohansoftwares.ohanmath.core.Marks
import java.io.File
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.concurrent.Executors

/** Everything the calculator screen shows, and what each key does to it. */
class Model(context: Context) {
    private val historyFile = File(context.filesDir, "history.tsv")
    private val prefs = context.getSharedPreferences("calc", Context.MODE_PRIVATE)
    private val io = Executors.newSingleThreadExecutor()

    val marks = DecimalFormatSymbols.getInstance().let { Marks(it.groupingSeparator.takeIf { g -> g != ' ' } ?: ' ', it.decimalSeparator) }

    var entry by mutableStateOf(Entry(prefs.getString("text", "") ?: "", prefs.getBoolean("evaluated", false)))
        private set
    /** The sum that produced the result on screen, shown small above it. */
    var previous by mutableStateOf(prefs.getString("previous", "") ?: "")
        private set
    /** A failed `=`, in words; cleared by the next key. */
    var error by mutableStateOf<String?>(null)
        private set
    var history by mutableStateOf(load())
        private set
    var angle by mutableStateOf(if (prefs.getString("angle", "DEG") == "RAD") Angle.RAD else Angle.DEG)

    /** The memory register (M+, M−, MR, MC); null when empty. Kept between launches. */
    var memory by mutableStateOf(prefs.getString("memory", null)?.let { runCatching { BigDecimal(it) }.getOrNull() })
        private set

    /** The scientific keys are showing. */
    var scientific by mutableStateOf(prefs.getBoolean("scientific", false))

    val lastAnswer: BigDecimal? get() = history.firstOrNull()?.result?.let { r -> (Calc.evaluate(r) as? Answer.Ok)?.value }

    val preview: Answer? get() = if (entry.evaluated) null else Calc.preview(entry.text, angle, lastAnswer)

    fun press(key: Key) {
        error = null
        if (key == Key.Clear) previous = ""
        if (entry.evaluated && key !is Key.Op && key != Key.Percent && key != Key.Sign) previous = ""
        entry = entry.press(key)
    }

    /** `=`: the answer replaces the sum, which goes on the tape. */
    fun equals(): Boolean {
        if (entry.text.isEmpty() || entry.evaluated) return false
        var text = entry.text
        while (text.isNotEmpty() && text.last() in "+−×÷^") text = text.dropLast(1)
        text += ")".repeat(Entry(text).openCount().coerceAtLeast(0))
        return when (val a = Calc.evaluate(text, angle, lastAnswer)) {
            is Answer.Ok -> {
                val plain = Format.plain(a.value)
                if (plain == text) return false // "=" on a bare number does nothing
                previous = text
                entry = Entry(plain, evaluated = true)
                history = History.add(history, Line(text, plain, System.currentTimeMillis()))
                saveHistory()
                true
            }
            is Answer.Err -> { error = a.reason; false }
        }
    }

    /** Puts the cursor at [at] in the typed text; typing then goes there. */
    fun moveCursor(at: Int) {
        error = null
        if (entry.evaluated) previous = ""
        entry = entry.moveTo(at)
    }

    /** What is on screen as a number: the result, or what the sum comes to so far. */
    private fun value(): BigDecimal? {
        if (entry.text.isEmpty()) return null
        var text = entry.text
        while (text.isNotEmpty() && text.last() in "+−×÷^") text = text.dropLast(1)
        text += ")".repeat(Entry(text).openCount().coerceAtLeast(0))
        return (Calc.evaluate(text, angle, lastAnswer) as? Answer.Ok)?.value
    }

    /** M+ and M−: false when there is no number to add. */
    fun memoryAdd(sign: Int): Boolean {
        val v = value() ?: return false
        memory = (memory ?: BigDecimal.ZERO).add(if (sign < 0) v.negate() else v, Calc.MC)
        prefs.edit().putString("memory", memory!!.toPlainString()).apply()
        return true
    }

    fun memoryRecall() {
        val m = memory ?: return
        val plain = Format.plain(m)
        // A negative number goes in brackets, so 5 MR(−2) is 5×(−2) and not 5−2.
        press(Key.Insert(if (plain.startsWith("−") && entry.text.isNotEmpty()) "($plain)" else plain))
    }

    fun memoryClear() { memory = null; prefs.edit().remove("memory").apply() }

    /** Takes a number from the unit converter into the sum. */
    fun use(number: String) {
        error = null
        if (entry.evaluated) { previous = ""; entry = Entry() }
        press(Key.Insert(if (number.startsWith("−") && entry.text.isNotEmpty()) "($number)" else number))
    }

    fun reuse(line: Line) {
        error = null
        previous = line.expression
        entry = Entry(line.result, evaluated = true)
    }

    fun forget(line: Line) { history = history - line; saveHistory() }
    fun clearHistory() { history = emptyList(); saveHistory() }

    fun paste(text: String) {
        val number = text.trim().replace(marks.group.toString(), "").replace(" ", "").replace(marks.decimal, '.').replace('-', '−')
        if (!Regex("−?\\d+(\\.\\d+)?(E−?\\d+)?").matches(number)) return
        press(Key.Insert(number))
    }

    fun shown(s: String) = Format.group(s, marks)

    fun save() {
        prefs.edit().putString("text", entry.text).putBoolean("evaluated", entry.evaluated)
            .putString("previous", previous).putString("angle", angle.name).putBoolean("scientific", scientific).apply()
    }

    private fun load(): List<Line> = runCatching { History.decode(historyFile.readText()) }.getOrDefault(emptyList())

    private fun saveHistory() {
        val text = History.encode(history)
        io.execute { runCatching { historyFile.writeText(text) } }
    }
}
