package com.ohansoftwares.ohanmath.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalcTest {
    private fun eval(s: String, angle: Angle = Angle.DEG): String = when (val a = Calc.evaluate(s, angle)) {
        is Answer.Ok -> Format.plain(a.value)
        is Answer.Err -> "ERR:${a.reason}"
    }

    @Test fun precedence() {
        assertEquals("14", eval("2+3×4"))
        assertEquals("20", eval("(2+3)×4"))
        assertEquals("1", eval("8÷4÷2"))
        assertEquals("−6", eval("−2×3"))
        assertEquals("512", eval("2^3^2")) // right to left
    }

    @Test fun noFloatNoise() {
        assertEquals("0.3", eval("0.1+0.2"))
        assertEquals("0.333333333333", eval("1÷3"))
        assertEquals("0.666666666667", eval("2÷3"))
        assertEquals("1", eval("1÷3×3"))
    }

    @Test fun percentLikeAShopTill() {
        assertEquals("220", eval("200+10%"))
        assertEquals("180", eval("200−10%"))
        assertEquals("20", eval("200×10%"))
        assertEquals("0.1", eval("10%"))
        assertEquals("2000", eval("200÷10%"))
        assertEquals("55", eval("50+10%")) // relative to what is on the left
    }

    @Test fun implicitMultiplication() {
        assertEquals("12", eval("3(4)"))
        assertEquals("6", eval("(2)(3)"))
        assertEquals("6.28318530718", eval("2π"))
    }

    @Test fun errorsInWords() {
        assertEquals("ERR:Can't divide by 0", eval("5÷0"))
        assertEquals("ERR:Close the bracket", eval("(2+3"))
        assertEquals("ERR:Check the expression", eval("2+"))
        assertEquals("ERR:No square root of a negative", eval("√(−4)"))
    }

    @Test fun scientific() {
        assertEquals("0", eval("sin(180)"))
        assertEquals("1", eval("sin(90)"))
        assertEquals("0.5", eval("cos(60)"))
        assertEquals("0", eval("sin(π)", Angle.RAD))
        assertEquals("2", eval("log(100)"))
        assertEquals("1", eval("ln(e)"))
        assertEquals("120", eval("5!"))
        assertEquals("3", eval("√(9)"))
        assertEquals("30", eval("asin(0.5)"))
        assertTrue(eval("tan(90)").startsWith("ERR"))
    }

    @Test fun bigAndSmall() {
        assertEquals("1E20", eval("10^20"))
        assertEquals("1.5E−9", eval("1.5÷10^9"))
        assertEquals("3", eval("1.5E20÷0.5E20"))
        assertEquals("999999999999", eval("999999999999"))
    }

    @Test fun preview() {
        assertNull(Calc.preview("12"))
        assertNull(Calc.preview("−12"))
        assertEquals(Answer.Ok(java.math.BigDecimal("5")), Calc.preview("2+3×"))
        assertEquals(Answer.Ok(java.math.BigDecimal("10")), Calc.preview("2×(2+3"))
        assertEquals(Answer.Err("Can't divide by 0"), Calc.preview("5÷0"))
    }
}

class PreviewTest {
    @Test fun waitingFunctionsHaveNoPreviewAndDontThrow() {
        kotlin.test.assertNull(Calc.preview("sin("))
        kotlin.test.assertNull(Calc.preview("2×sin("))
        kotlin.test.assertNull(Calc.preview("√(("))
    }

    @Test fun previewsOpenFunctions() {
        assertEquals("0.5", Format.plain((Calc.preview("sin(30") as Answer.Ok).value))
        assertEquals("1", Format.plain((Calc.preview("2×sin(30") as Answer.Ok).value))
    }
}
