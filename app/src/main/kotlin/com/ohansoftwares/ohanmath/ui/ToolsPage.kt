package com.ohansoftwares.ohanmath.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohanmath.core.Dates
import com.ohansoftwares.ohanmath.core.Format
import com.ohansoftwares.ohanmath.core.Graph
import com.ohansoftwares.ohanmath.core.Marks
import com.ohansoftwares.ohanmath.core.Money
import com.ohansoftwares.ohanmath.core.Prog
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class Tool(val label: String) { TIP("Tip"), DISCOUNT("Discount"), VAT("VAT"), LOAN("Loan"), DATES("Dates"), PROGRAMMER("Programmer"), GRAPH("Graph") }

/** What each tool holds, kept while the app is open so you can step away to the keypad and back. */
class ToolState(prefs: android.content.SharedPreferences) {
    private val p = prefs
    var tool by mutableStateOf(runCatching { Tool.valueOf(prefs.getString("tool", null)!!) }.getOrDefault(Tool.TIP))
    var bill by mutableStateOf(""); var tip by mutableStateOf(prefs.getString("tip", "15")!!); var people by mutableStateOf(2); var roundUp by mutableStateOf(false)
    var price by mutableStateOf(""); var off by mutableStateOf("20")
    var amount by mutableStateOf(""); var rate by mutableStateOf(prefs.getString("vat", "16")!!); var included by mutableStateOf(false)
    var loan by mutableStateOf(""); var interest by mutableStateOf("12"); var years by mutableStateOf("3")
    var between by mutableStateOf(true)
    var from by mutableStateOf(LocalDate.now().toString()); var to by mutableStateOf(LocalDate.now().plusDays(30).toString()); var plus by mutableStateOf("90")
    var base by mutableStateOf(16); var prog by mutableStateOf("")
    var fx by mutableStateOf(prefs.getString("fx", "sin(x)")!!)

    fun keep() { p.edit().putString("tool", tool.name).putString("tip", tip).putString("vat", rate).putString("fx", fx).apply() }
}

/** Typed money and percentages, with the phone's decimal mark or a point. */
private fun num(s: String, marks: Marks): BigDecimal? =
    runCatching { BigDecimal(s.trim().replace(marks.group.toString(), "").replace(marks.decimal, '.').replace('−', '-')) }.getOrNull()

@Composable
fun ToolsPage(s: ToolState, marks: Marks, onUse: (String) -> Unit, onClose: () -> Unit) {
    BackHandler { s.keep(); onClose() }
    Box(Modifier.fillMaxSize().background(Black)) {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            Header("Tools", onBack = { s.keep(); onClose() })
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Tool.entries) { t ->
                    val on = t == s.tool
                    Box(Modifier.press(t.label) { s.tool = t }.background(if (on) White else Card, CircleShape).padding(horizontal = 18.dp, vertical = 11.dp)) {
                        Say(t.label, size = 14.sp, color = if (on) Black else Grey, weight = 500)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (s.tool == Tool.GRAPH) GraphTool(s, Modifier.weight(1f))
            else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                when (s.tool) {
                    Tool.TIP -> TipTool(s, marks, onUse)
                    Tool.DISCOUNT -> DiscountTool(s, marks, onUse)
                    Tool.VAT -> VatTool(s, marks, onUse)
                    Tool.LOAN -> LoanTool(s, marks, onUse)
                    Tool.DATES -> DatesTool(s, onUse)
                    Tool.PROGRAMMER -> ProgTool(s, onUse)
                    Tool.GRAPH -> {}
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Label(text: String) = Caption(text, Modifier.padding(start = 6.dp, top = 12.dp, bottom = 8.dp))

/** The answer, big, with a way to take it to the keypad. */
@Composable
private fun Answer(label: String, value: String?, plain: String?, onUse: (String) -> Unit, rows: List<Pair<String, String>> = emptyList()) {
    Spacer(Modifier.height(16.dp))
    Column(Modifier.fillMaxWidth().card(26.dp).padding(20.dp)) {
        Caption(label)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotText(value ?: "—", Modifier.weight(1f), size = 40.sp, color = if (value == null) Faint else White)
            if (plain != null) Pill("Use", dark = true) { onUse(plain) }
        }
        rows.forEach { (k, v) ->
            Spacer(Modifier.height(10.dp))
            Row { Say(k, Modifier.weight(1f), size = 15.sp, color = Grey); Say(v, size = 15.sp, weight = 500) }
        }
    }
}

private fun plain(v: BigDecimal) = Format.plain(v)

@Composable
private fun Stepper(value: Int, words: String, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().card(26.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.MINUS, "Fewer", size = 44.dp) { onChange((value - 1).coerceAtLeast(1)) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            DotText("$value", size = 30.sp)
            Say(words, size = 12.sp, color = Grey)
        }
        RoundButton(Icons.PLUS, "More", size = 44.dp) { onChange((value + 1).coerceAtMost(99)) }
    }
}

@Composable
private fun Quick(options: List<String>, chosen: String, onPick: (String) -> Unit) {
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == chosen
            Box(Modifier.press("$o%") { onPick(o) }.background(if (on) White else Raised, CircleShape).padding(horizontal = 16.dp, vertical = 9.dp)) {
                Say("$o%", size = 14.sp, color = if (on) Black else White, weight = 500)
            }
        }
    }
}

@Composable
private fun TipTool(s: ToolState, marks: Marks, onUse: (String) -> Unit) {
    Label("Bill")
    Field(s.bill, { s.bill = it }, "0${marks.decimal}00", keyboard = KeyboardType.Decimal)
    Label("Tip")
    Field(s.tip, { s.tip = it }, "Percent", keyboard = KeyboardType.Decimal)
    Quick(listOf("0", "10", "15", "20"), s.tip) { s.tip = it }
    Label("People")
    Stepper(s.people, if (s.people == 1) "person" else "people") { s.people = it }
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Say("Round each share up", size = 16.sp)
            Say("The extra goes to the tip", size = 13.sp, color = Grey)
        }
        Toggle(s.roundUp) { s.roundUp = it }
    }
    val bill = num(s.bill, marks); val tip = num(s.tip, marks)
    val r = if (bill != null && tip != null) Money.split(bill, tip, s.people, s.roundUp) else null
    Answer(
        if (s.people == 1) "You pay" else "Each pays", r?.let { Money.text(it.each, marks) }, r?.let { plain(it.each) }, onUse,
        if (r == null) emptyList() else listOf("Tip" to Money.text(r.tip, marks), "Total" to Money.text(r.total, marks)),
    )
}

@Composable
private fun DiscountTool(s: ToolState, marks: Marks, onUse: (String) -> Unit) {
    Label("Price")
    Field(s.price, { s.price = it }, "0${marks.decimal}00", keyboard = KeyboardType.Decimal)
    Label("Off")
    Field(s.off, { s.off = it }, "Percent", keyboard = KeyboardType.Decimal)
    Quick(listOf("10", "20", "25", "50"), s.off) { s.off = it }
    val price = num(s.price, marks); val off = num(s.off, marks)
    val r = if (price != null && off != null) Money.discount(price, off) else null
    Answer("You pay", r?.let { Money.text(it.second, marks) }, r?.let { plain(it.second) }, onUse, if (r == null) emptyList() else listOf("You save" to Money.text(r.first, marks)))
}

@Composable
private fun VatTool(s: ToolState, marks: Marks, onUse: (String) -> Unit) {
    Choice(listOf(false, true), s.included, { if (it) "Remove VAT" else "Add VAT" }, Modifier.fillMaxWidth()) { s.included = it }
    Label(if (s.included) "Price with VAT" else "Price before VAT")
    Field(s.amount, { s.amount = it }, "0${marks.decimal}00", keyboard = KeyboardType.Decimal)
    Label("Rate")
    Field(s.rate, { s.rate = it }, "Percent", keyboard = KeyboardType.Decimal)
    Quick(listOf("5", "16", "20", "23"), s.rate) { s.rate = it }
    val a = num(s.amount, marks); val rate = num(s.rate, marks)
    val r = if (a != null && rate != null) Money.vat(a, rate, s.included) else null
    val main = if (s.included) r?.first else r?.third
    Answer(
        if (s.included) "Before VAT" else "With VAT", main?.let { Money.text(it, marks) }, main?.let(::plain), onUse,
        if (r == null) emptyList() else listOf("VAT" to Money.text(r.second, marks), (if (s.included) "With VAT" else "Before VAT") to Money.text(if (s.included) r.third else r.first, marks)),
    )
}

@Composable
private fun LoanTool(s: ToolState, marks: Marks, onUse: (String) -> Unit) {
    Label("Borrow")
    Field(s.loan, { s.loan = it }, "0${marks.decimal}00", keyboard = KeyboardType.Decimal)
    Label("Interest a year")
    Field(s.interest, { s.interest = it }, "Percent", keyboard = KeyboardType.Decimal)
    Label("Years")
    Field(s.years, { s.years = it }, "Years", keyboard = KeyboardType.Decimal)
    val a = num(s.loan, marks); val i = num(s.interest, marks); val y = num(s.years, marks)
    val months = y?.multiply(BigDecimal(12))?.setScale(0, java.math.RoundingMode.HALF_UP)?.toInt()
    val r = if (a != null && i != null && months != null) Money.loan(a, i, months) else null
    Answer(
        "Each month", r?.let { Money.text(it.first, marks) }, r?.let { plain(it.first) }, onUse,
        if (r == null) emptyList() else listOf("Payments" to "$months", "Total paid" to Money.text(r.second, marks), "Interest" to Money.text(r.third, marks)),
    )
}

private val dayFormat = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)

@Composable
private fun DatesTool(s: ToolState, onUse: (String) -> Unit) {
    Choice(listOf(true, false), s.between, { if (it) "Days between" else "Add days" }, Modifier.fillMaxWidth()) { s.between = it }
    Label("From")
    DateField(s.from) { s.from = it }
    if (s.between) {
        Label("To")
        DateField(s.to) { s.to = it }
        val a = Dates.parse(s.from); val b = Dates.parse(s.to)
        val r = if (a != null && b != null) Dates.between(a, b) else null
        Answer(
            "Days", r?.let { "${it.days}" }, r?.let { "${it.days}" }, onUse,
            if (r == null) emptyList() else listOf(
                "Weeks" to (if (r.restDays == 0L) "${r.weeks}" else "${r.weeks} and ${r.restDays} days"),
                "In months" to Dates.words(r.period),
                "Weekdays" to "${r.workdays}",
            ),
        )
    } else {
        Label("Days to add (minus to go back)")
        Field(s.plus, { s.plus = it }, "Days", keyboard = KeyboardType.Number)
        val a = Dates.parse(s.from); val n = s.plus.trim().replace('−', '-').toLongOrNull()
        val d = if (a != null && n != null) runCatching { a.plusDays(n) }.getOrNull() else null
        Answer("Date", d?.format(dayFormat), null, onUse)
    }
}

@Composable
private fun DateField(value: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Field(value, onChange, "YYYY-MM-DD", Modifier.weight(1f), keyboard = KeyboardType.Number)
        Spacer(Modifier.width(8.dp))
        Pill("Today", dark = true) { onChange(LocalDate.now().toString()) }
    }
    val d = Dates.parse(value)
    Say(d?.format(dayFormat) ?: if (value.isBlank()) "" else "Write it as 2026-12-30", Modifier.padding(start = 18.dp, top = 6.dp), size = 13.sp, color = if (d == null) Faint else Grey)
}

@Composable
private fun ProgTool(s: ToolState, onUse: (String) -> Unit) {
    val bases = listOf(16, 10, 8, 2)
    Choice(bases, s.base, { when (it) { 16 -> "HEX"; 10 -> "DEC"; 8 -> "OCT"; else -> "BIN" } }, Modifier.fillMaxWidth()) { b ->
        // Keep the number, shown in the new base.
        val v = runCatching { Prog.evaluate(s.prog, s.base) }.getOrNull()
        s.base = b
        if (v != null) s.prog = Prog.show(v, b).replace(" ", "")
    }
    Label("Number or sum")
    Field(s.prog, { s.prog = it.uppercase() }, if (s.base == 16) "FF & 0F" else "12 << 2", keyboard = KeyboardType.Ascii)
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("AND" to "&", "OR" to "|", "XOR" to "^", "NOT" to "~", "<<" to "<<", ">>" to ">>").forEach { (k, sym) ->
            Box(Modifier.weight(1f).press(k) { s.prog = s.prog.trimEnd() + (if (sym == "~") " ~" else " $sym ") }.background(Raised, CircleShape).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Say(k, size = 13.sp, weight = 500)
            }
        }
    }
    val v = runCatching { if (s.prog.isBlank()) null else Prog.evaluate(s.prog, s.base) }
    val value = v.getOrNull()
    Spacer(Modifier.height(16.dp))
    Column(Modifier.fillMaxWidth().card(26.dp).padding(20.dp)) {
        val problem = v.exceptionOrNull()?.message
        if (value == null) {
            Caption("Answer"); Spacer(Modifier.height(6.dp))
            Say(problem ?: "Type a number in base ${s.base}", color = Grey)
        } else {
            bases.forEach { b ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Say(when (b) { 16 -> "HEX"; 10 -> "DEC"; 8 -> "OCT"; else -> "BIN" }, Modifier.width(52.dp), size = 13.sp, color = if (b == s.base) White else Faint, weight = 500)
                    Say(Prog.show(value, b), Modifier.weight(1f), size = if (b == 2) 13.sp else 18.sp, weight = 500, color = if (b == s.base) White else Grey)
                }
            }
            Spacer(Modifier.height(8.dp))
            Pill("Use ${value}", Modifier.fillMaxWidth(), dark = true) { onUse(if (value < 0) "−${-value}" else "$value") }
        }
    }
}

/** y = f(x): pinch to zoom, drag to move, tap to read a point. */
@Composable
private fun GraphTool(s: ToolState, modifier: Modifier) {
    var cx by remember { mutableDoubleStateOf(0.0) }
    var cy by remember { mutableDoubleStateOf(0.0) }
    var span by remember { mutableDoubleStateOf(20.0) } // x units across the width
    var probe by remember { mutableStateOf<Double?>(null) }
    val compiled = remember(s.fx) { Graph.compile(s.fx) }
    val measure = rememberTextMeasurer()
    val small = TextStyle(fontFamily = Grotesk, fontSize = 11.sp, color = Faint)
    val probeStyle = TextStyle(fontFamily = Grotesk, fontSize = 13.sp, color = White)
    Column(modifier.padding(horizontal = 16.dp)) {
        Field(s.fx, { s.fx = it; probe = null }, "A function of x, like x^2 − 2", keyboard = KeyboardType.Ascii, lead = Icons.FUNCTION)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("sin(x)", "x^2", "1÷x", "√(x)", "ln(x)").forEach { f ->
                Box(Modifier.weight(1f).press(f) { s.fx = f; probe = null }.background(if (s.fx == f) White else Raised, CircleShape).padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Say(f, size = 12.sp, weight = 500, color = if (s.fx == f) Black else White)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Say(
                when (compiled) {
                    is Graph.Compiled.Err -> compiled.reason
                    is Graph.Compiled.Ok -> "x from ${Graph.label(cx - span / 2)} to ${Graph.label(cx + span / 2)} · radians"
                },
                Modifier.weight(1f), size = 13.sp, color = if (compiled is Graph.Compiled.Err) White else Grey, lines = 1,
            )
            Pill("Reset", dark = true) { cx = 0.0; cy = 0.0; span = 20.0; probe = null }
        }
        val f = (compiled as? Graph.Compiled.Ok)?.f
        Canvas(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp).card(26.dp)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val per = span / size.width
                        cx -= pan.x * per; cy += pan.y * per
                        span = (span / zoom).coerceIn(1e-6, 1e7)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { p -> probe = cx - span / 2 + p.x * span / size.width }
                },
        ) {
            val w = size.width; val h = size.height
            val per = span / w // units per pixel, the same both ways
            fun sx(x: Double) = ((x - (cx - span / 2)) / per).toFloat()
            fun sy(y: Double) = (h / 2 - (y - cy) / per).toFloat()
            val step = Graph.step(span)
            // Grid as dots where the lines cross, like the rest of the family.
            val x0 = Math.floor((cx - span / 2) / step) * step
            val yTop = cy + h / 2 * per; val yBottom = cy - h / 2 * per
            val y0 = Math.floor(yBottom / step) * step
            var gx = x0
            while (gx <= cx + span / 2) {
                var gy = y0
                while (gy <= yTop) { drawCircle(Line, 1.6.dp.toPx(), Offset(sx(gx), sy(gy))); gy += step }
                gx += step
            }
            // Axes, and their numbers.
            val ax = sy(0.0); val ay = sx(0.0)
            if (ax in 0f..h) drawLine(Faint, Offset(0f, ax), Offset(w, ax), 1.dp.toPx())
            if (ay in 0f..w) drawLine(Faint, Offset(ay, 0f), Offset(ay, h), 1.dp.toPx())
            gx = x0
            while (gx <= cx + span / 2) {
                if (abs(gx) > step / 2) {
                    val t = measure.measure(Graph.label(gx), small)
                    drawText(t, topLeft = Offset(sx(gx) - t.size.width / 2, (ax.coerceIn(0f, h - 40f) + 6f)))
                }
                gx += step
            }
            var gy = y0
            while (gy <= yTop) {
                if (abs(gy) > step / 2) {
                    val t = measure.measure(Graph.label(gy), small)
                    drawText(t, topLeft = Offset((ay.coerceIn(0f, w - 80f) + 8f), sy(gy) - t.size.height / 2))
                }
                gy += step
            }
            if (f == null) return@Canvas
            // The curve: lifted where it breaks or leaps off the screen (1/x at 0, tan at 90°).
            val path = Path()
            var down = false
            var lastY = 0f
            val n = (w / 2).toInt()
            for (k in 0..n) {
                val px = k * 2f
                val y = runCatching { f(cx - span / 2 + px * per) }.getOrDefault(Double.NaN)
                val py = sy(y)
                val ok = !y.isNaN() && !y.isInfinite() && py > -h * 4 && py < h * 5
                if (!ok) { down = false; continue }
                if (down && abs(py - lastY) > h * 1.5f) down = false
                if (down) path.lineTo(px, py) else path.moveTo(px, py)
                down = true; lastY = py
            }
            drawPath(path, White, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            probe?.let { x ->
                val y = runCatching { f(x) }.getOrDefault(Double.NaN)
                val px = sx(x)
                drawLine(Raised, Offset(px, 0f), Offset(px, h), 1.dp.toPx())
                if (!y.isNaN() && !y.isInfinite()) {
                    val py = sy(y)
                    drawCircle(Red, 6.dp.toPx(), Offset(px, py))
                    val t = measure.measure("x = ${Graph.label(x)}   y = ${Graph.label(y)}", probeStyle)
                    val left = (px - t.size.width / 2).coerceIn(28f, w - t.size.width - 28f)
                    val pad = 10.dp.toPx()
                    drawRoundRect(Raised, Offset(left - pad, 16f), androidx.compose.ui.geometry.Size(t.size.width + pad * 2, t.size.height + pad), androidx.compose.ui.geometry.CornerRadius(99f))
                    drawText(t, topLeft = Offset(left, 16f + pad / 2))
                }
            }
        }
    }
}
