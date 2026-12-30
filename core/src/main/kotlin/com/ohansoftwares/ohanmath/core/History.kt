package com.ohansoftwares.ohanmath.core

/** One finished sum on the history tape. */
data class Line(val expression: String, val result: String, val at: Long)

/** The history tape, newest first, and its file form: one line each, tab-separated. */
object History {
    const val KEEP = 500

    fun add(list: List<Line>, line: Line): List<Line> {
        // Pressing = twice on the same sum should not fill the tape.
        if (list.firstOrNull()?.let { it.expression == line.expression && it.result == line.result } == true) return list
        return (listOf(line) + list).take(KEEP)
    }

    fun encode(list: List<Line>): String = list.joinToString("\n") { "${it.at}\t${clean(it.expression)}\t${clean(it.result)}" }

    fun decode(text: String): List<Line> = text.lineSequence().mapNotNull { row ->
        val p = row.split('\t')
        if (p.size != 3) return@mapNotNull null
        val at = p[0].toLongOrNull() ?: return@mapNotNull null
        Line(p[1], p[2], at)
    }.take(KEEP).toList()

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')
}
