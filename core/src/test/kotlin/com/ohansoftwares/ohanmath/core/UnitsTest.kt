package com.ohansoftwares.ohanmath.core

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UnitsTest {
    private fun conv(group: String, v: String, from: String, to: String): String {
        val g = Units.group(group)
        return Format.plain(Units.convert(BigDecimal(v), g.unit(from), g.unit(to))!!)
    }

    @Test fun length() {
        assertEquals("1.609344", conv("Length", "1", "mi", "km"))
        assertEquals("12", conv("Length", "1", "ft", "in"))
        assertEquals("100", conv("Length", "1", "m", "cm"))
    }

    @Test fun temperature() {
        assertEquals("212", conv("Temperature", "100", "°C", "°F"))
        assertEquals("0", conv("Temperature", "32", "°F", "°C"))
        assertEquals("−40", conv("Temperature", "-40", "°C", "°F"))
        assertEquals("273.15", conv("Temperature", "0", "°C", "K"))
        assertEquals("−459.67", conv("Temperature", "0", "K", "°F"))
    }

    @Test fun fuelGoesBothWays() {
        assertEquals("20", conv("Fuel", "5", "L/100 km", "km/L"))
        assertEquals("5", conv("Fuel", "20", "km/L", "L/100 km"))
        assertEquals("23.5214583333", conv("Fuel", "10", "L/100 km", "mpg"))
        assertNull(Units.convert(BigDecimal.ZERO, Units.group("Fuel").unit("L/100 km"), Units.group("Fuel").unit("km/L")))
    }

    @Test fun others() {
        assertEquals("1024", conv("Data", "1", "MiB", "KiB"))
        assertEquals("2.20462262185", conv("Mass", "1", "kg", "lb"))
        assertEquals("100", conv("Speed", "27.7777777777777777777777777777777778", "m/s", "km/h"))
        assertEquals("1.5", conv("Time", "90", "min", "h"))
        assertEquals("2.47105381467", conv("Area", "1", "ha", "ac"))
        assertEquals("3.785411784", conv("Volume", "1", "gal", "L"))
    }

    @Test fun everyGroupHasSensibleDefaults() {
        for (g in Units.GROUPS) {
            assert(g.from in g.units.indices && g.to in g.units.indices && g.from != g.to) { g.name }
            assertEquals(g.units.size, g.units.map { it.symbol }.toSet().size, g.name)
        }
    }
}
