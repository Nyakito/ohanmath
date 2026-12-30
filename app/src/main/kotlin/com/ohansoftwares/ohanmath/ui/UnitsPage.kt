package com.ohansoftwares.ohanmath.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohanmath.Converter
import com.ohansoftwares.ohanmath.core.Format
import com.ohansoftwares.ohanmath.core.Marks
import com.ohansoftwares.ohanmath.core.Measure
import com.ohansoftwares.ohanmath.core.Units

/** The unit converter: pick a kind, two units, and type into either one. */
@Composable
fun UnitsPage(c: Converter, marks: Marks, onUse: (String) -> Unit, onClose: () -> Unit) {
    var picking by remember { mutableStateOf<Boolean?>(null) } // which side's unit is being picked
    BackHandler(picking == null, onClose)
    Box(Modifier.fillMaxSize().background(Black)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Header("Units", onBack = onClose)
            Groups(c)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Side(c, marks, bottom = false, onPick = { picking = false })
                    Side(c, marks, bottom = true, onPick = { picking = true })
                }
            }
            Spacer(Modifier.height(14.dp))
            Pad(c, onUse = { c.outputPlain?.let(onUse) })
            Spacer(Modifier.height(12.dp))
        }
        Panel(picking != null, onClose = { picking = null }, title = c.group.name) {
            val bottom = picking == true
            val chosen = if (bottom) c.bottom else c.top
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                items(c.group.units, key = { it.symbol }) { m ->
                    Item(m.name, m.symbol, onClick = { c.setUnit(bottom, m); picking = null }) {
                        if (m === chosen) Icon(Icons.CHECK, size = 20.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Groups(c: Converter) {
    val list = rememberLazyListState()
    LaunchedEffect(Unit) { list.scrollToItem((Units.GROUPS.indexOf(c.group) - 1).coerceAtLeast(0)) }
    LazyRow(state = list, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Units.GROUPS, key = { it.name }) { g ->
            val on = g === c.group
            Box(
                Modifier.press(g.name) { c.choose(g) }.background(if (on) White else Card, CircleShape).padding(horizontal = 18.dp, vertical = 11.dp),
            ) { Say(g.name, size = 14.sp, color = if (on) Black else Grey, weight = 500) }
        }
    }
}

/** One unit and its number. The side being typed into has a white edge and white digits. */
@Composable
private fun Side(c: Converter, marks: Marks, bottom: Boolean, onPick: () -> Unit) {
    val typing = c.typingBottom == bottom
    val unit: Measure = if (bottom) c.bottom else c.top
    val text = if (typing) Format.group(c.input, marks).ifEmpty { "0" } else c.output?.let { Format.result(it, marks) } ?: "—"
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Card)
            .border(1.dp, if (typing) Grey else Color.Transparent, RoundedCornerShape(26.dp))
            .press(sink = 0.98f, haptic = !typing) { c.typeInto(bottom) }
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
    ) {
        Row(
            Modifier.clip(CircleShape).press("Change unit", sink = 0.95f, onClick = onPick).background(Raised, CircleShape).padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Say(unit.name, size = 14.sp, weight = 500)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.DOWN, size = 16.dp, color = Grey)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.height(62.dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.BottomEnd) { Shrink(text, color = if (typing) White else Grey) }
            Spacer(Modifier.width(10.dp))
            Say(unit.symbol, Modifier.padding(bottom = 8.dp), size = 18.sp, color = Grey)
        }
    }
}

/** Dot digits that shrink to fit, so long answers stay on one line. */
@Composable
private fun Shrink(text: String, color: Color) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        val avail = constraints.maxWidth.toFloat()
        val wide = remember(text) { measurer.measure(dotted(text), TextStyle(fontFamily = Dots, fontWeight = FontWeight(900), fontSize = 100.sp), softWrap = false).size.width.toFloat() }
        val size = (100f * avail * 0.97f / wide.coerceAtLeast(1f)).coerceIn(22f, 56f)
        DotText(text, size = size.sp, color = color, align = TextAlign.End)
    }
}

private data class UKey(val label: String, val say: String, val dark: Boolean = false, val white: Boolean = false, val act: (Converter) -> Unit)

private val KEYS = listOf(
    listOf(UKey("7", "7") { it.digit('7') }, UKey("8", "8") { it.digit('8') }, UKey("9", "9") { it.digit('9') }, UKey("⌫", "Delete", dark = true) { it.back() }),
    listOf(UKey("4", "4") { it.digit('4') }, UKey("5", "5") { it.digit('5') }, UKey("6", "6") { it.digit('6') }, UKey("AC", "Clear", dark = true) { it.clear() }),
    listOf(UKey("1", "1") { it.digit('1') }, UKey("2", "2") { it.digit('2') }, UKey("3", "3") { it.digit('3') }, UKey("±", "Change sign", dark = true) { it.sign() }),
    listOf(UKey(".", "Point") { it.dot() }, UKey("0", "0") { it.digit('0') }, UKey("⇅", "Swap units", dark = true) { it.swap() }, UKey("Use", "Use in the calculator", white = true) {}),
)

@Composable
private fun Pad(c: Converter, onUse: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        KEYS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k ->
                    val bg = when { k.white -> White; k.dark -> Raised; else -> Card }
                    Box(
                        Modifier.weight(1f).height(64.dp).press(k.say, sink = 0.92f) { if (k.white) onUse() else k.act(c) }.background(bg, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            k.label[0].isDigit() -> DotText(k.label, size = 30.sp)
                            k.label == "⌫" -> Icon(Icons.BACKSPACE)
                            k.label == "⇅" -> Icon(Icons.SWAP)
                            else -> Say(k.label, size = if (k.label.length > 1) 18.sp else 28.sp, color = if (k.white) Black else White, weight = 500)
                        }
                    }
                }
            }
        }
    }
}
