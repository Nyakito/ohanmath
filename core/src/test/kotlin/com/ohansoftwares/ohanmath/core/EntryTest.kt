package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class EntryTest {
    private fun type(vararg keys: Key, from: Entry = Entry()) = keys.fold(from) { e, k -> e.press(k) }.text
    private fun d(c: Char) = Key.Digit(c)
    private fun op(c: Char) = Key.Op(c)

    @Test fun digitsAndLeadingZeros() {
        assertEquals("105", type(d('0'), d('1'), d('0'), d('5')))
        assertEquals("0.5", type(Key.Dot, d('5')))
        assertEquals("2.5", type(d('2'), Key.Dot, Key.Dot, d('5')))
    }

    @Test fun operatorsReplaceEachOther() {
        assertEquals("5×", type(d('5'), op('+'), op('×')))
        assertEquals("5×−", type(d('5'), op('×'), op('−')))
        assertEquals("5+", type(d('5'), op('×'), op('−'), op('+')))
        assertEquals("", type(op('×')))
        assertEquals("−", type(op('−')))
    }

    @Test fun bracketKey() {
        assertEquals("(2+3)", type(Key.Brackets, d('2'), op('+'), d('3'), Key.Brackets))
        assertEquals("2×(", type(d('2'), Key.Brackets))
        assertEquals("(2)×4", type(Key.Open, d('2'), Key.Close, d('4')))
    }

    @Test fun sign() {
        assertEquals("−7", type(d('7'), Key.Sign))
        assertEquals("7", type(d('7'), Key.Sign, Key.Sign))
        assertEquals("5+3", type(d('5'), op('−'), d('3'), Key.Sign))
        assertEquals("5−3", type(d('5'), op('+'), d('3'), Key.Sign))
        assertEquals("4×−3", type(d('4'), op('×'), d('3'), Key.Sign))
    }

    @Test fun backspace() {
        assertEquals("12", type(d('1'), d('2'), d('3'), Key.Back))
        assertEquals("2×", Entry("2×sin(").press(Key.Back).text)
    }

    @Test fun afterEquals() {
        val done = Entry("42", evaluated = true)
        assertEquals("7", done.press(d('7')).text)
        assertEquals("42+", done.press(op('+')).text)
        assertEquals("0.", done.press(Key.Dot).text)
    }

    @Test fun insertMultipliesNextToAValue() {
        assertEquals("2×π", type(d('2'), Key.Insert("π")))
        assertEquals("3!", type(d('3'), Key.Insert("!")))
        assertEquals("sin(", type(Key.Insert("sin(")))
    }

    @Test fun formatGroupsAndMarks() {
        assertEquals("1,234,567.891", Format.group("1234567.891"))
        assertEquals("12,345×6", Format.group("12345×6"))
        assertEquals("1.5E20", Format.group("1.5E20"))
        assertEquals("1 234,5", Format.result(BigDecimal("1234.5"), Marks(' ', ',')))
    }

    @Test fun historyRoundTrip() {
        val list = History.add(History.add(emptyList(), Line("1+1", "2", 10)), Line("2×3", "6", 20))
        assertEquals(list, History.decode(History.encode(list)))
        assertEquals(2, History.add(list, Line("2×3", "6", 30)).size) // same sum twice: kept once
    }
}

class CursorTest {
    private fun d(c: Char) = Key.Digit(c)

    @Test fun typesInTheMiddle() {
        val e = Entry("12+34").moveTo(2).press(d('5'))
        assertEquals("125+34", e.text)
        assertEquals(3, e.cursor)
    }

    @Test fun backspaceInTheMiddle() {
        val e = Entry("125+34").moveTo(3).press(Key.Back)
        assertEquals("12+34", e.text)
        assertEquals(2, e.cursor)
    }

    @Test fun backspaceTakesAWholeFunction() {
        val e = Entry("2×sin(30)").moveTo(6).press(Key.Back)
        assertEquals("2×30)", e.text)
    }

    @Test fun neverStopsInsideAFunctionName() {
        assertEquals(6, Entry("2×sin(30)").moveTo(4).cursor)
        assertEquals(3, Entry("Ans+1").moveTo(1).cursor)
    }

    @Test fun samesRulesAsAtTheEnd() {
        // An operator after an operator replaces it, in the middle too.
        assertEquals("5×3", Entry("5+3").moveTo(2).press(Key.Op('×')).text)
        // A digit straight after a bracket gets its ×.
        assertEquals("(2)×4+1", Entry("(2)+1").moveTo(3).press(d('4')).text)
    }

    @Test fun clearClearsEverything() {
        assertEquals("", Entry("5+3").moveTo(1).press(Key.Clear).text)
    }

    @Test fun movingTheCursorAfterEqualsEditsTheResult() {
        val e = Entry("120", evaluated = true).moveTo(1).press(d('5'))
        assertEquals("1520", e.text)
        assertEquals(false, e.evaluated)
    }

    @Test fun powerNeedsAValue() {
        assertEquals("", Entry().press(Key.Insert("^2")).text)
        assertEquals("3^2", Entry("3").press(Key.Insert("^2")).text)
    }
}
