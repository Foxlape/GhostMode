package com.ghostmode.app.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimCarriersTest {

    private fun card(carrier: String?, isEmpty: Boolean = false) = SimCard(carrier, isEmpty)

    @Test
    fun twoSims() {
        assertEquals(listOf(card("Vodafone"), card("Three")), SimCarriers.parse("Vodafone,Three\n", "LOADED,LOADED"))
    }

    @Test
    fun absentStateMakesAnEmptySlot() {
        assertEquals(listOf(card(null, isEmpty = true), card("Three")), SimCarriers.parse(",Three", "ABSENT,LOADED"))
        assertEquals(listOf(card("Vodafone"), card(null, isEmpty = true)), SimCarriers.parse("Vodafone,", "READY,ABSENT"))
    }

    @Test
    fun aSimWithoutANameIsNotEmpty() {
        // Some SIMs report no operator name; they are still there and must stay selectable.
        assertEquals(listOf(card(null), card("Three")), SimCarriers.parse(",Three", "LOADED,LOADED"))
    }

    @Test
    fun anUnknownStateIsNotEmpty() {
        assertEquals(listOf(card("Vodafone"), card(null)), SimCarriers.parse("Vodafone,", "READY,NOT_READY"))
        assertEquals(listOf(card("Vodafone"), card("Three")), SimCarriers.parse("Vodafone,Three", "LOADED"))
    }

    @Test
    fun singleSim() {
        assertEquals(listOf(card("Vodafone")), SimCarriers.parse("Vodafone", "LOADED"))
    }

    @Test
    fun namesAreTrimmed() {
        assertEquals(listOf(card("Vodafone UK"), card("Three")), SimCarriers.parse(" Vodafone UK , Three ", "LOADED, LOADED"))
    }

    @Test
    fun nothingReadable() {
        assertEquals(emptyList<SimCard>(), SimCarriers.parse(null, null))
        assertEquals(emptyList<SimCard>(), SimCarriers.parse("", "\n"))
    }

    @Test
    fun slotIsEmptyOnlyWhenKnownToBe() {
        val onlySim2 = SimCarriers.parse(",Three", "ABSENT,LOADED")
        assertTrue(SimCarriers.isSlotEmpty(0, onlySim2))
        assertFalse(SimCarriers.isSlotEmpty(1, onlySim2))
        // Nothing was read, so nothing is greyed out.
        assertFalse(SimCarriers.isSlotEmpty(0, emptyList()))
    }

    @Test
    fun aSlotTheListLacksDoesNotExist() {
        val singleSimPhone = SimCarriers.parse("Vodafone", "LOADED")
        assertFalse(SimCarriers.isSlotEmpty(0, singleSimPhone))
        assertTrue(SimCarriers.isSlotEmpty(1, singleSimPhone))
    }

    @Test
    fun insertedCount() {
        assertEquals(1, SimCarriers.insertedCount(SimCarriers.parse(",Three", "ABSENT,LOADED")))
        assertEquals(2, SimCarriers.insertedCount(SimCarriers.parse("A,B", "LOADED,LOADED")))
        assertEquals(2, SimCarriers.insertedCount(SimCarriers.parse(",Three", "LOADED,LOADED")))
        assertNull(SimCarriers.insertedCount(emptyList()))
    }
}
