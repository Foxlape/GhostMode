package com.ghostmode.app.system

import org.junit.Assert.assertEquals
import org.junit.Test

class SimCarriersTest {

    @Test
    fun twoSims() {
        assertEquals(listOf("Vodafone", "Three"), SimCarriers.parse("Vodafone,Three\n"))
    }

    @Test
    fun emptySlotHasNoName() {
        assertEquals(listOf(null, "Three"), SimCarriers.parse(",Three"))
        assertEquals(listOf("Vodafone", null), SimCarriers.parse("Vodafone,"))
    }

    @Test
    fun singleSim() {
        assertEquals(listOf("Vodafone"), SimCarriers.parse("Vodafone"))
    }

    @Test
    fun namesAreTrimmed() {
        assertEquals(listOf("Vodafone UK", "Three"), SimCarriers.parse(" Vodafone UK , Three "))
    }

    @Test
    fun nothingReadable() {
        assertEquals(emptyList<String?>(), SimCarriers.parse(null))
        assertEquals(emptyList<String?>(), SimCarriers.parse(""))
        assertEquals(emptyList<String?>(), SimCarriers.parse("\n"))
    }
}
