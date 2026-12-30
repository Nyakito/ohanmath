package com.ohansoftwares.ohanmath.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohanmath.Converter
import com.ohansoftwares.ohanmath.Model
import com.ohansoftwares.ohanmath.core.Angle
import com.ohansoftwares.ohanmath.core.Answer
import com.ohansoftwares.ohanmath.core.Format
import com.ohansoftwares.ohanmath.core.Key
import com.ohansoftwares.ohanmath.core.Line
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class Tint { DIGIT, OP, FN, EQUALS }

private data class Pad(val label: String, val key: Key?, val tint: Tint, val say: String = label)

private val PAD = listOf(
    listOf(Pad("AC", Key.Clear, Tint.FN, "Clear"), Pad("( )", Key.Brackets, Tint.FN, "Brackets"), Pad("%", Key.Percent, Tint.FN, "Percent"), Pad("÷", Key.Op('÷'), Tint.OP, "Divide")),
    listOf(Pad("7", Key.Digit('7'), Tint.DIGIT), Pad("8", Key.Digit('8'), Tint.DIGIT), Pad("9", Key.Digit('9'), Tint.DIGIT), Pad("×", Key.Op('×'), Tint.OP, "Times")),
    listOf(Pad("4", Key.Digit('4'), Tint.DIGIT), Pad("5", Key.Digit('5'), Tint.DIGIT), Pad("6", Key.Digit('6'), Tint.DIGIT), Pad("−", Key.Op('−'), Tint.OP, "Minus")),
    listOf(Pad("1", Key.Digit('1'), Tint.DIGIT), Pad("2", Key.Digit('2'), Tint.DIGIT), Pad("3", Key.Digit('3'), Tint.DIGIT), Pad("+", Key.Op('+'), Tint.OP, "Plus")),
    listOf(Pad("±", Key.Sign, Tint.DIGIT, "Change sign"), Pad("0", Key.Digit('0'), Tint.DIGIT), Pad(".", Key.Dot, Tint.DIGIT, "Point"), Pad("=", null, Tint.EQUALS, "Equals")),
)

@Composable
fun CalcScreen(model: Model, units: Converter, tools: ToolState) {
    val context = LocalContext.current
    var historyOpen by remember { mutableStateOf(false) }
    var unitsOpen by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(note) { if (note != null) { delay(1400); note = null } }
    val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }

    Box(Modifier.fillMaxSize().background(Black)) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp)) {
            Display(
                model, Modifier.weight(1f).fillMaxWidth(), onSettings = { settingsOpen = true },
                onCopy = { text ->
                    clipboard.setPrimaryClip(ClipData.newPlainText("Result", text))
                    note = "Copied"
                },
                onPaste = {
                    val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (clip != null) model.paste(clip) else note = "Nothing to paste"
                },
            )
            Toolbar(model, onHistory = { historyOpen = true }, onUnits = { unitsOpen = true }, onTools = { toolsOpen = true })
            Spacer(Modifier.height(12.dp))
            AnimatedVisibility(model.scientific, enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 600f)) + fadeIn(), exit = shrinkVertically(tween(180)) + fadeOut(tween(120))) {
                Scientific(model, onNote = { note = it })
            }
            Keypad(model)
            Spacer(Modifier.height(12.dp))
        }

        Panel(historyOpen, onClose = { historyOpen = false }, title = "History") {
            HistoryList(model, onPick = { model.reuse(it); historyOpen = false })
        }

        AnimatedVisibility(unitsOpen, enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 500f)) { it }, exit = slideOutHorizontally(tween(220)) { it }) {
            UnitsPage(units, model.marks, onUse = { model.use(it); unitsOpen = false }, onClose = { unitsOpen = false })
        }

        AnimatedVisibility(toolsOpen, enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 500f)) { it }, exit = slideOutHorizontally(tween(220)) { it }) {
            ToolsPage(tools, model.marks, onUse = { model.use(it); tools.keep(); toolsOpen = false }, onClose = { toolsOpen = false })
        }

        AnimatedVisibility(settingsOpen, enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 500f)) { it }, exit = slideOutHorizontally(tween(220)) { it }) {
            SettingsScreen(model, onNote = { note = it }, onBack = { settingsOpen = false })
        }

        AnimatedVisibility(
            note != null, Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(top = 12.dp),
            enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it },
        ) {
            Box(Modifier.clip(CircleShape).background(Raised).padding(horizontal = 18.dp, vertical = 10.dp)) { Say(note ?: "", size = 14.sp, weight = 500) }
        }
    }
}

@Composable
private fun Display(model: Model, modifier: Modifier, onSettings: () -> Unit, onCopy: (String) -> Unit, onPaste: () -> Unit) {
    val entry = model.entry
    val preview = model.preview
    val error = model.error
    Box(modifier) {
    Row(Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // The angle only matters, so only shows, when the sum has trigonometry in it.
        val trig = (entry.text + " " + model.previous).let { t -> listOf("sin(", "cos(", "tan(").any { it in t } }
        if (trig) Caption(if (model.angle == Angle.DEG) "DEG" else "RAD")
        model.memory?.let { Caption("M  " + Format.result(it, model.marks), color = White) }
    }
    RoundButton(Icons.SETTINGS, "Settings", Modifier.align(Alignment.TopEnd).padding(top = 4.dp), size = 40.dp, onClick = onSettings)
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
        if (entry.evaluated) {
            // The sum, small and grey, above its answer.
            Say(model.shown(model.previous), size = 22.sp, color = Grey, align = TextAlign.End, lines = 2,
                modifier = Modifier.fillMaxWidth().press(sink = 1f, haptic = false, onLongClick = onPaste) {})
            Spacer(Modifier.height(4.dp))
            Fit(model.shown(entry.text), max = 96f, min = 30f, color = White, modifier = Modifier.press(sink = 0.97f, haptic = false, onLongClick = { onCopy(entry.text.replace('−', '-')) }) {})
        } else {
            Expression(model, onPaste)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.height(56.dp), contentAlignment = Alignment.CenterEnd) {
                when {
                    error != null -> Say(error, size = 20.sp, color = Red, weight = 500)
                    preview is Answer.Ok -> Fit(Format.result(preview.value, model.marks), max = 48f, min = 22f, color = Grey,
                        modifier = Modifier.press(sink = 0.97f, haptic = false, onLongClick = { onCopy(Format.plain(preview.value).replace('−', '-')) }) {})
                    preview is Answer.Err -> Say(preview.reason, size = 18.sp, color = Faint)
                }
            }
        }
    }
    }
}

/** Dot-matrix text on one line that shrinks to fit the width, measured, not guessed. */
@Composable
private fun Fit(text: String, max: Float, min: Float, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        val avail = constraints.maxWidth.toFloat()
        val wide = remember(text) { measurer.measure(dotted(text), TextStyle(fontFamily = Dots, fontWeight = FontWeight(900), fontSize = 100.sp), softWrap = false).size.width.toFloat() }
        val size by animateFloatAsState((100f * avail * 0.97f / wide.coerceAtLeast(1f)).coerceIn(min, max), spring(stiffness = 600f), label = "fit")
        DotText(text, modifier, size = size.sp, color = color, align = TextAlign.End)
    }
}

/**
 * The expression: large while short, smaller as it grows, then wrapping onto more lines.
 * Tap to put a red cursor anywhere and type there; hold to paste.
 */
@Composable
private fun Expression(model: Model, onPaste: () -> Unit) {
    val entry = model.entry
    val marks = model.marks
    val text = model.shown(entry.text).ifEmpty { "0" }
    val measurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val blink by rememberInfiniteTransition(label = "cursor").animateFloat(
        1f, 0f, infiniteRepeatable(keyframes { durationMillis = 1060; 1f at 0; 1f at 530; 0f at 531; 0f at 1060 }), label = "blink",
    )
    // Positions in the grouped text on screen and in the typed text differ by the grouping marks.
    val shownCursor = if (entry.atEnd || entry.text.isEmpty()) -1 else {
        var raw = 0; var i = 0
        while (i < text.length && raw < entry.cursor) { if (text[i] != marks.group) raw++; i++ }
        i
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        val avail = constraints.maxWidth.toFloat()
        val wide = remember(text) { measurer.measure(text, TextStyle(fontFamily = Grotesk, fontSize = 100.sp), softWrap = false).size.width.toFloat() }
        val size by animateFloatAsState((100f * avail * 0.97f / wide.coerceAtLeast(1f)).coerceIn(34f, 76f), spring(stiffness = 600f), label = "wrap")
        BasicText(
            text,
            Modifier.fillMaxWidth()
                .pointerInput(text, entry.text.isEmpty()) {
                    detectTapGestures(
                        onLongPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onPaste() },
                        onTap = { pos ->
                            val l = layout ?: return@detectTapGestures
                            if (entry.text.isEmpty()) return@detectTapGestures
                            val shown = l.getOffsetForPosition(pos)
                            model.moveCursor(text.take(shown).count { it != marks.group })
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    )
                }
                .drawWithContent {
                    drawContent()
                    val l = layout
                    if (shownCursor >= 0 && l != null && shownCursor <= l.layoutInput.text.length) {
                        val r = l.getCursorRect(shownCursor)
                        val w = 3.dp.toPx()
                        drawRect(Red.copy(alpha = blink), Offset(r.left - w / 2, r.top + r.height * 0.12f), Size(w, r.height * 0.76f))
                    }
                },
            TextStyle(color = if (entry.text.isEmpty()) Faint else White, fontFamily = Grotesk, fontSize = size.sp, lineHeight = (size * 1.2f).sp, textAlign = TextAlign.End),
            maxLines = 4, overflow = TextOverflow.Ellipsis, onTextLayout = { layout = it },
        )
    }
}

@Composable
private fun Toolbar(model: Model, onHistory: () -> Unit, onUnits: () -> Unit, onTools: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RoundButton(Icons.HISTORY, "History", size = 46.dp, onClick = onHistory)
        RoundButton(Icons.FUNCTION, if (model.scientific) "Hide scientific keys" else "Scientific keys", size = 46.dp, on = model.scientific) { model.scientific = !model.scientific }
        RoundButton(Icons.RULER, "Units", size = 46.dp, onClick = onUnits)
        RoundButton(Icons.TOOLS, "Tools", size = 46.dp, onClick = onTools)
        Spacer(Modifier.weight(1f))
        RoundButton(Icons.BACKSPACE, "Delete", size = 46.dp, enabled = model.entry.text.isNotEmpty(),
            onLongClick = { model.press(Key.Clear) }) { model.press(Key.Back) }
    }
}

@Composable
private fun Keypad(model: Model) {
    val tick = rememberTick()
    // With the scientific keys out, the main keys turn into wide pills so the display keeps its room.
    val shape by animateFloatAsState(if (model.scientific) 1.55f else 1f, spring(dampingRatio = 0.85f, stiffness = 600f), label = "keys")
    Column(verticalArrangement = Arrangement.spacedBy(if (model.scientific) 8.dp else 12.dp)) {
        PAD.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { p ->
                    val bg = when (p.tint) { Tint.DIGIT -> Card; Tint.OP -> Raised; Tint.FN -> Raised; Tint.EQUALS -> White }
                    val fg = when (p.tint) { Tint.EQUALS -> Black; Tint.FN -> Grey; else -> White }
                    Box(
                        Modifier.weight(1f).aspectRatio(shape).clip(CircleShape).background(bg)
                            .press(p.say, sink = 0.9f) { if (p.key != null) model.press(p.key) else if (model.equals()) tick(true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (p.tint == Tint.DIGIT && p.label[0].isDigit()) DotText(p.label, size = if (model.scientific) 30.sp else 36.sp, color = fg)
                        else Say(p.label, size = if (p.label.length > 1) 22.sp else if (model.scientific) 28.sp else 34.sp, color = fg, weight = 500)
                    }
                }
            }
        }
    }
}

/** The scientific keys: a drawer of smaller pills above the pad. */
@Composable
private fun Scientific(model: Model, onNote: (String) -> Unit) {
    var inv by remember { mutableStateOf(false) }
    fun put(s: String) = model.press(Key.Insert(s))
    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey(if (model.angle == Angle.DEG) "DEG" else "RAD", if (model.angle == Angle.DEG) "Degrees, tap for radians" else "Radians, tap for degrees", strong = true) {
                model.angle = if (model.angle == Angle.DEG) Angle.RAD else Angle.DEG
            }
            SciKey(if (inv) "sin⁻¹" else "sin", if (inv) "Arc sine" else "Sine") { put(if (inv) "asin(" else "sin(") }
            SciKey(if (inv) "cos⁻¹" else "cos", if (inv) "Arc cosine" else "Cosine") { put(if (inv) "acos(" else "cos(") }
            SciKey(if (inv) "tan⁻¹" else "tan", if (inv) "Arc tangent" else "Tangent") { put(if (inv) "atan(" else "tan(") }
            SciKey("INV", if (inv) "Inverse on" else "Inverse", on = inv, strong = true) { inv = !inv }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey(if (inv) "eˣ" else "ln", if (inv) "e to the power" else "Natural log") { put(if (inv) "e^(" else "ln(") }
            SciKey(if (inv) "10ˣ" else "log", if (inv) "10 to the power" else "Log") { put(if (inv) "10^(" else "log(") }
            SciKey("√", "Square root") { put("√(") }
            SciKey(if (inv) "x³" else "x²", if (inv) "Cube" else "Square") { put(if (inv) "^3" else "^2") }
            SciKey("xʸ", "Power") { model.press(Key.Op('^')) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey("π", "Pi") { put("π") }
            SciKey("e", "e") { put("e") }
            SciKey("x!", "Factorial") { put("!") }
            SciKey("(", "Open bracket") { model.press(Key.Open) }
            SciKey(")", "Close bracket") { model.press(Key.Close) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val has = model.memory != null
            SciKey("MC", "Clear memory", dim = !has) { model.memoryClear() }
            SciKey("MR", "Recall memory", dim = !has) { model.memoryRecall() }
            SciKey("M+", "Add to memory") { if (!model.memoryAdd(1)) onNote("Nothing to add") }
            SciKey("M−", "Take from memory") { if (!model.memoryAdd(-1)) onNote("Nothing to take") }
            SciKey("Ans", "Last answer", dim = model.history.isEmpty()) { put("Ans") }
        }
    }
}

@Composable
private fun RowScope.SciKey(label: String, say: String, on: Boolean = false, strong: Boolean = false, dim: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(42.dp).press(say, sink = 0.9f, onClick = onClick).background(if (on) White else Card, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Say(label, size = 15.sp, weight = 500, color = when { on -> Black; dim -> Faint; strong -> White; else -> Grey })
    }
}

@Composable
private fun HistoryList(model: Model, onPick: (Line) -> Unit) {
    val list = model.history
    if (list.isEmpty()) {
        Empty("EMPTY", "Your sums appear here after you press =.")
        return
    }
    val time = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
        items(list, key = { it.at.toString() + it.expression }) { line ->
            Swipe(onGone = { model.forget(line) }) {
                Column(
                    Modifier.fillMaxWidth().clip(CircleShape).press(sink = 0.98f) { onPick(line) }.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        Say(time.format(Date(line.at)), size = 12.sp, color = Faint)
                        Spacer(Modifier.weight(1f))
                        Say(model.shown(line.expression), size = 15.sp, color = Grey, align = TextAlign.End, lines = 2)
                    }
                    DotText("= " + model.shown(line.result), size = 26.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Say("Swipe a sum away to delete it.", size = 13.sp, color = Faint, modifier = Modifier.weight(1f))
        Pill("Clear all", dark = true) { model.clearHistory() }
    }
}

/** Swipe sideways past a third of the width to remove. */
@Composable
private fun Swipe(onGone: () -> Unit, content: @Composable () -> Unit) {
    val x = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var width by remember { mutableStateOf(1) }
    Box(
        Modifier.fillMaxWidth()
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .offset { IntOffset(x.value.roundToInt(), 0) }
            .alpha(1f - (abs(x.value) / width).coerceIn(0f, 0.8f))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(x.value) > width / 3f) { x.animateTo(if (x.value > 0) width.toFloat() else -width.toFloat(), tween(160)); onGone() }
                            else x.animateTo(0f, spring())
                        }
                    },
                    onDragCancel = { scope.launch { x.animateTo(0f) } },
                ) { _, d -> scope.launch { x.snapTo(x.value + d) } }
            },
    ) { content() }
}
