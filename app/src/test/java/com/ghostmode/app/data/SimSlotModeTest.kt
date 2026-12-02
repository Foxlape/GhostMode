package com.ghostmode.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SimSlotModeTest {

    private val bothInserted = listOf("Vodafone", "Three")
    private val onlySim2 = listOf(null, "Three")
    private val onlySim1 = listOf("Vodafone", null)

    @Test
    fun withoutEmptySlot_keepsAChoiceThatHasASim() {
        assertEquals(SimSlotMode.SIM_1, SimSlotMode.SIM_1.withoutEmptySlot(bothInserted))
        assertEquals(SimSlotMode.SIM_2, SimSlotMode.SIM_2.withoutEmptySlot(onlySim2))
        assertEquals(SimSlotMode.SIM_1, SimSlotMode.SIM_1.withoutEmptySlot(onlySim1))
    }

    @Test
    fun withoutEmptySlot_movesToTheSimThatIsThere() {
        assertEquals(SimSlotMode.SIM_2, SimSlotMode.SIM_1.withoutEmptySlot(onlySim2))
        assertEquals(SimSlotMode.SIM_1, SimSlotMode.SIM_2.withoutEmptySlot(onlySim1))
    }

    @Test
    fun withoutEmptySlot_fallsBackToBothWhenNoSimIsThere() {
        assertEquals(SimSlotMode.ALL, SimSlotMode.SIM_1.withoutEmptySlot(listOf(null, null)))
    }

    @Test
    fun withoutEmptySlot_changesNothingWhenTheCarriersAreUnknown() {
        assertEquals(SimSlotMode.SIM_1, SimSlotMode.SIM_1.withoutEmptySlot(emptyList()))
        assertEquals(SimSlotMode.ALL, SimSlotMode.ALL.withoutEmptySlot(onlySim2))
    }
}
