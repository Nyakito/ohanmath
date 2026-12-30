package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * A unit, by how to get to its group's base unit and back. Most are a factor; temperature
 * also has an offset, and fuel economy in L/100 km is the inverse of km/L.
 */
class Measure(val name: String, val symbol: String, private val toBase: (BigDecimal) -> BigDecimal, private val fromBase: (BigDecimal) -> BigDecimal) {
    fun base(v: BigDecimal) = toBase(v)
    fun of(base: BigDecimal) = fromBase(base)

    companion object {
        private val MC = MathContext(34, RoundingMode.HALF_EVEN)

        /** [factor] base units in one of this unit. */
        fun times(name: String, symbol: String, factor: String): Measure {
            val f = BigDecimal(factor)
            return Measure(name, symbol, { it.multiply(f, MC) }, { it.divide(f, MC) })
        }

        /** base = value × scale + shift. */
        fun affine(name: String, symbol: String, scale: String, shift: String): Measure {
            val a = BigDecimal(scale); val b = BigDecimal(shift)
            return Measure(name, symbol, { it.multiply(a, MC).add(b, MC) }, { it.subtract(b, MC).divide(a, MC) })
        }

        /** base = k ÷ value, like L/100 km against km/L. */
        fun inverse(name: String, symbol: String, k: String): Measure {
            val c = BigDecimal(k)
            fun inv(v: BigDecimal): BigDecimal = if (v.signum() == 0) throw ArithmeticException("Division by zero") else c.divide(v, MC)
            return Measure(name, symbol, ::inv, ::inv)
        }
    }
}

class Group(val name: String, val units: List<Measure>, val from: Int, val to: Int) {
    fun unit(symbol: String) = units.first { it.symbol == symbol }
}

object Units {
    /** Converts, or null when there is no answer (0 L/100 km has no km/L). */
    fun convert(v: BigDecimal, from: Measure, to: Measure): BigDecimal? = try {
        if (from === to) v else to.of(from.base(v))
    } catch (e: ArithmeticException) {
        null
    }

    private fun t(name: String, symbol: String, factor: String) = Measure.times(name, symbol, factor)

    val GROUPS: List<Group> = listOf(
        Group("Length", listOf(
            t("Millimetres", "mm", "0.001"), t("Centimetres", "cm", "0.01"), t("Metres", "m", "1"), t("Kilometres", "km", "1000"),
            t("Inches", "in", "0.0254"), t("Feet", "ft", "0.3048"), t("Yards", "yd", "0.9144"), t("Miles", "mi", "1609.344"),
            t("Nautical miles", "nmi", "1852"),
        ), from = 3, to = 7),
        Group("Area", listOf(
            t("Square centimetres", "cm²", "0.0001"), t("Square metres", "m²", "1"), t("Hectares", "ha", "10000"), t("Square kilometres", "km²", "1000000"),
            t("Square inches", "in²", "0.00064516"), t("Square feet", "ft²", "0.09290304"), t("Square yards", "yd²", "0.83612736"),
            t("Acres", "ac", "4046.8564224"), t("Square miles", "mi²", "2589988.110336"),
        ), from = 1, to = 5),
        Group("Volume", listOf(
            t("Millilitres", "mL", "0.001"), t("Litres", "L", "1"), t("Cubic metres", "m³", "1000"),
            t("Teaspoons", "tsp", "0.00492892159375"), t("Tablespoons", "tbsp", "0.0147867647825"), t("Fluid ounces (US)", "fl oz", "0.0295735295625"),
            t("Cups (US)", "cup", "0.2365882365"), t("Pints (US)", "pt", "0.473176473"), t("Quarts (US)", "qt", "0.946352946"),
            t("Gallons (US)", "gal", "3.785411784"), t("Gallons (UK)", "gal UK", "4.54609"),
        ), from = 1, to = 9),
        Group("Mass", listOf(
            t("Milligrams", "mg", "0.000001"), t("Grams", "g", "0.001"), t("Kilograms", "kg", "1"), t("Tonnes", "t", "1000"),
            t("Ounces", "oz", "0.028349523125"), t("Pounds", "lb", "0.45359237"), t("Stones", "st", "6.35029318"),
        ), from = 2, to = 5),
        Group("Temperature", listOf(
            Measure.affine("Celsius", "°C", "1", "0"),
            Measure.affine("Fahrenheit", "°F", "0.5555555555555555555555555555555556", "-17.77777777777777777777777777777778"),
            Measure.affine("Kelvin", "K", "1", "-273.15"),
        ), from = 0, to = 1),
        Group("Speed", listOf(
            t("Metres per second", "m/s", "1"), t("Kilometres per hour", "km/h", "0.2777777777777777777777777777777778"),
            t("Miles per hour", "mph", "0.44704"), t("Knots", "kn", "0.5144444444444444444444444444444444"), t("Feet per second", "ft/s", "0.3048"),
        ), from = 1, to = 2),
        Group("Time", listOf(
            t("Milliseconds", "ms", "0.001"), t("Seconds", "s", "1"), t("Minutes", "min", "60"), t("Hours", "h", "3600"),
            t("Days", "d", "86400"), t("Weeks", "wk", "604800"), t("Years (365 days)", "yr", "31536000"),
        ), from = 3, to = 2),
        Group("Data", listOf(
            t("Bits", "bit", "0.125"), t("Bytes", "B", "1"), t("Kilobytes", "kB", "1000"), t("Megabytes", "MB", "1000000"),
            t("Gigabytes", "GB", "1000000000"), t("Terabytes", "TB", "1000000000000"),
            t("Kibibytes", "KiB", "1024"), t("Mebibytes", "MiB", "1048576"), t("Gibibytes", "GiB", "1073741824"), t("Tebibytes", "TiB", "1099511627776"),
        ), from = 4, to = 8),
        Group("Fuel", listOf(
            t("Kilometres per litre", "km/L", "1"),
            Measure.inverse("Litres per 100 km", "L/100 km", "100"),
            t("Miles per gallon (US)", "mpg", "0.4251437074302720034011496594421760"),
            t("Miles per gallon (UK)", "mpg UK", "0.3540061899346471363303410183256381"),
        ), from = 1, to = 2),
    )

    fun group(name: String) = GROUPS.firstOrNull { it.name == name } ?: GROUPS[0]
}
