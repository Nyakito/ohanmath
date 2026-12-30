package com.ohansoftwares.ohanmath.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import com.ohansoftwares.ohanmath.Model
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
fun CalcScreen(model: Model) {
    val context = LocalContext.current
    var historyOpen by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(note) { if (note != null) { delay(1400); note = null } }
    val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }

    Box(Modifier.fillMaxSize().background(Black)) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp)) {
            Display(
                model, Modifier.weight(1f).fillMaxWidth(),
                onCopy = { text ->
                    clipboard.setPrimaryClip(ClipData.newPlainText("Result", text))
                    note = "Copied"
                },
                onPaste = {
                    val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (clip != null) model.paste(clip) else note = "Nothing to paste"
                },
            )
            Toolbar(model, onHistory = { historyOpen = true })
            Spacer(Modifier.height(12.dp))
            Keypad(model)
            Spacer(Modifier.height(12.dp))
        }

        AnimatedVisibility(
            note != null, Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(top = 12.dp),
            enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it },
        ) {
            Box(Modifier.clip(CircleShape).background(Raised).padding(horizontal = 18.dp, vertical = 10.dp)) { Say(note ?: "", size = 14.sp, weight = 500) }
        }

        Panel(historyOpen, onClose = { historyOpen = false }, title = "History") {
            HistoryList(model, onPick = { model.reuse(it); historyOpen = false })
        }
    }
}

@Composable
private fun Display(model: Model, modifier: Modifier, onCopy: (String) -> Unit, onPaste: () -> Unit) {
    val entry = model.entry
    val preview = model.preview
    val error = model.error
    Column(modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
        if (entry.evaluated) {
            // The sum, small and grey, above its answer.
            Say(model.shown(model.previous), size = 22.sp, color = Grey, align = TextAlign.End, lines = 2,
                modifier = Modifier.fillMaxWidth().press(sink = 1f, haptic = false, onLongClick = onPaste) {})
            Spacer(Modifier.height(4.dp))
            Fit(model.shown(entry.text), max = 96f, min = 30f, color = White, modifier = Modifier.press(sink = 0.97f, haptic = false, onLongClick = { onCopy(entry.text.replace('−', '-')) }) {})
        } else {
            val text = model.shown(entry.text).ifEmpty { "0" }
            FitWrap(text, color = if (entry.text.isEmpty()) Faint else White,
                modifier = Modifier.fillMaxWidth().press(sink = 1f, haptic = false, onLongClick = onPaste) {})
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

/** The expression: large while short, smaller as it grows, then wrapping onto more lines. */
@Composable
private fun FitWrap(text: String, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        val avail = constraints.maxWidth.toFloat()
        val wide = remember(text) { measurer.measure(text, TextStyle(fontFamily = Grotesk, fontSize = 100.sp), softWrap = false).size.width.toFloat() }
        val size by animateFloatAsState((100f * avail * 0.97f / wide.coerceAtLeast(1f)).coerceIn(34f, 76f), spring(stiffness = 600f), label = "wrap")
        Say(text, modifier, size = size.sp, color = color, align = TextAlign.End, lines = 4)
    }
}

@Composable
private fun Toolbar(model: Model, onHistory: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.HISTORY, "History", size = 46.dp, onClick = onHistory)
        Spacer(Modifier.weight(1f))
        RoundButton(Icons.BACKSPACE, "Delete", size = 46.dp, enabled = model.entry.text.isNotEmpty(),
            onLongClick = { model.press(Key.Clear) }) { model.press(Key.Back) }
    }
}

@Composable
private fun Keypad(model: Model) {
    val tick = rememberTick()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PAD.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { p ->
                    val bg = when (p.tint) { Tint.DIGIT -> Card; Tint.OP -> Raised; Tint.FN -> Raised; Tint.EQUALS -> White }
                    val fg = when (p.tint) { Tint.EQUALS -> Black; Tint.FN -> Grey; else -> White }
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(bg)
                            .press(p.say, sink = 0.9f) { if (p.key != null) model.press(p.key) else if (model.equals()) tick(true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (p.tint == Tint.DIGIT && p.label[0].isDigit()) DotText(p.label, size = 36.sp, color = fg)
                        else Say(p.label, size = if (p.label.length > 1) 22.sp else 34.sp, color = fg, weight = 500)
                    }
                }
            }
        }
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
