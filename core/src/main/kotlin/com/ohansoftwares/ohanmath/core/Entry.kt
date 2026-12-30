package com.ohansoftwares.ohanmath.core

/** A key on the pad. */
sealed interface Key {
    data class Digit(val d: Char) : Key
    data object Dot : Key
    data class Op(val op: Char) : Key // + − × ÷ ^
    data object Percent : Key
    data object Open : Key
    data object Close : Key
    data object Brackets : Key // one key that opens or closes, whichever makes sense
    data object Sign : Key
    data object Back : Key
    data object Clear : Key
    /** Anything else typed in whole: `sin(`, `π`, `!`, or a pasted number. */
    data class Insert(val text: String) : Key
}

/**
 * What has been typed, and the rules for each key. Immutable: [press] returns the next state.
 * [evaluated] is true right after `=`, when a digit starts afresh but an operator carries on.
 *
 * [cursor] is where the next key goes. Keys follow the same rules in the middle as at the end:
 * they act on the text before the cursor, and the rest is put back after it.
 */
data class Entry(val text: String = "", val evaluated: Boolean = false, val cursor: Int = text.length) {

    val atEnd get() = cursor >= text.length

    fun press(key: Key): Entry {
        if (atEnd || key == Key.Clear) return end(key)
        val head = Entry(text.substring(0, cursor)).end(key)
        return Entry(head.text + text.substring(cursor), cursor = head.text.length)
    }

    /** Moves the cursor, never into the middle of `sin(` or `Ans`. */
    fun moveTo(at: Int): Entry {
        val i = at.coerceIn(0, text.length)
        val snapped = atoms().firstOrNull { i > it.first && i < it.last + 1 }?.let { it.last + 1 } ?: i
        return Entry(text, evaluated = false, cursor = snapped)
    }

    /** The ranges that are one symbol on screen: a function with its bracket, or `Ans`. */
    private fun atoms(): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var i = 0
        while (i < text.length) {
            val f = (Calc.FUNCTIONS.map { "$it(" } + "Ans").firstOrNull { text.startsWith(it, i) }
            if (f != null) { out += i until i + f.length; i += f.length } else i++
        }
        return out
    }

    private fun end(key: Key): Entry = when (key) {
        is Key.Digit -> digit(key.d)
        Key.Dot -> dot()
        is Key.Op -> op(key.op)
        Key.Percent -> if (endsValue()) append("%") else this
        Key.Open -> open()
        Key.Close -> if (openCount() > 0 && endsValue()) append(")") else this
        Key.Brackets -> if (openCount() > 0 && endsValue()) append(")") else open()
        Key.Sign -> sign()
        Key.Back -> back()
        Key.Clear -> Entry()
        is Key.Insert -> insert(key.text)
    }

    private fun base() = if (evaluated) copy(evaluated = false) else this
    private fun append(s: String) = Entry(text + s)

    private val last get() = text.lastOrNull()

    /** Ends in something that has a value: a digit, `)`, `%`, `!` or a constant. */
    fun endsValue() = last?.let { it.isDigit() || it in ").%!πe" } ?: false

    fun openCount(): Int {
        var n = 0
        for (c in text) { if (c == '(') n++ else if (c == ')') n-- }
        return n
    }

    /** The number being typed at the end, as a range in [text]. */
    private fun lastNumberStart(): Int {
        var i = text.length
        while (i > 0 && (text[i - 1].isDigit() || text[i - 1] == '.' || text[i - 1] == 'E' ||
                (text[i - 1] == '−' && i >= 2 && text[i - 2] == 'E'))) i--
        return i
    }

    private fun digit(d: Char): Entry {
        if (evaluated) return Entry(d.toString())
        if (last != null && last!! in ")%!πe") return append("×$d")
        val num = text.substring(lastNumberStart())
        if (num == "0") return Entry(text.dropLast(1) + d) // no leading zeros
        if (num.length >= 15 && 'E' !in num) return this // enough digits for anyone
        return append(d.toString())
    }

    private fun dot(): Entry {
        if (evaluated) return Entry("0.")
        val num = text.substring(lastNumberStart())
        if ('.' in num || 'E' in num) return this
        if (num.isEmpty()) return if (endsValue()) append("×0.") else append("0.")
        return append(".")
    }

    private fun op(o: Char): Entry {
        val b = base()
        val t = b.text
        if (t.isEmpty()) return if (o == '−') Entry("−") else this
        val l = t.last()
        if (l == '(') return if (o == '−') b.append("−") else b
        if (l in "+−×÷^") {
            // 5×− starts a negative number; otherwise the new operator replaces the old.
            if (o == '−' && l in "×÷^") return b.append("−")
            val before = t.dropLast(1)
            if (before.isEmpty()) return if (o == '−') Entry("−") else Entry()
            return when (before.last()) {
                '(' -> if (o == '−') b else Entry(before) // "(−" then + : drop the minus
                in "×÷^" -> Entry(before.dropLast(1) + o) // "5×−" then + : "5+"
                else -> Entry(before + o)
            }
        }
        if (l == '.') return Entry(t.dropLast(1) + o)
        return b.append(o.toString())
    }

    private fun open(): Entry {
        val b = base()
        return if (b.endsValue()) b.append("×(") else b.append("(")
    }

    /** Flips the sign of the number at the end: 5−3 ↔ 5+3, 4×3 ↔ 4×−3, 7 ↔ −7. */
    private fun sign(): Entry {
        val b = base()
        val t = b.text
        val start = b.lastNumberStart()
        if (start == t.length) return if (t.isEmpty() || t.last() in "(×÷^") b.append("−") else b
        val before = t.substring(0, start)
        val num = t.substring(start)
        val p = before.lastOrNull()
        return when {
            p == null -> Entry("−$num")
            p == '−' -> {
                val bb = before.dropLast(1)
                // A binary minus becomes plus; a unary one simply goes.
                if (bb.isNotEmpty() && (bb.last().isDigit() || bb.last() in ").%!πe")) Entry("$bb+$num") else Entry(bb + num)
            }
            p == '+' -> Entry(before.dropLast(1) + "−" + num)
            else -> Entry("$before−$num")
        }
    }

    private fun back(): Entry {
        val b = base()
        val t = b.text
        if (t.isEmpty()) return b
        for (f in Calc.FUNCTIONS) if (t.endsWith("$f(")) return Entry(t.dropLast(f.length + 1))
        if (t.endsWith("Ans")) return Entry(t.dropLast(3))
        return Entry(t.dropLast(1))
    }

    private fun insert(s: String): Entry {
        if (s.isEmpty()) return this
        val b = if (evaluated && (s.first().isDigit() || s.first() in "π(√" || Calc.FUNCTIONS.any { s.startsWith(it) })) Entry() else base()
        val first = s.first()
        val valueStart = first.isDigit() || first in "πe(√" || Calc.FUNCTIONS.any { s.startsWith(it) } || s.startsWith("Ans")
        if (first == '!' || first == '%' || first == '^') return if (b.endsValue()) b.append(s) else b
        return if (valueStart && b.endsValue()) b.append("×$s") else b.append(s)
    }
}
