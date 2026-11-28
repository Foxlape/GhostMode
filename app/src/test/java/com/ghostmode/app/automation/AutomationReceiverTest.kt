package com.ghostmode.app.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutomationReceiverTest {

    @Test
    fun timerMinutes_acceptsNumbersAndStrings() {
        assertEquals(60, AutomationReceiver.timerMinutes(60))
        assertEquals(90, AutomationReceiver.timerMinutes(90L))
        // Tasker sends every extra as a string.
        assertEquals(45, AutomationReceiver.timerMinutes(" 45 "))
    }

    @Test
    fun timerMinutes_ignoresMissingOrNonsense() {
        assertNull(AutomationReceiver.timerMinutes(null))
        assertNull(AutomationReceiver.timerMinutes("soon"))
        assertNull(AutomationReceiver.timerMinutes(0))
        assertNull(AutomationReceiver.timerMinutes(-5))
        assertNull(AutomationReceiver.timerMinutes(8 * 24 * 60))
    }
}
