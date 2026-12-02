package com.ghostmode.app.domain

import com.ghostmode.app.domain.WorkProfileTrigger.Action
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkProfileTriggerTest {

    @Test
    fun pausedProfile_turnsTheModeOn() {
        assertEquals(Action.TURN_ON, WorkProfileTrigger.action(profilePaused = true, isOn = false, ownsMode = false))
    }

    @Test
    fun pausedProfile_leavesAModeThatIsAlreadyOn() {
        assertEquals(Action.NONE, WorkProfileTrigger.action(profilePaused = true, isOn = true, ownsMode = false))
        assertEquals(Action.NONE, WorkProfileTrigger.action(profilePaused = true, isOn = true, ownsMode = true))
    }

    @Test
    fun resumedProfile_turnsOffOnlyWhatItTurnedOn() {
        assertEquals(Action.TURN_OFF, WorkProfileTrigger.action(profilePaused = false, isOn = true, ownsMode = true))
        assertEquals(Action.NONE, WorkProfileTrigger.action(profilePaused = false, isOn = true, ownsMode = false))
    }

    @Test
    fun resumedProfile_doesNothingWhenTheModeIsOff() {
        assertEquals(Action.NONE, WorkProfileTrigger.action(profilePaused = false, isOn = false, ownsMode = false))
        assertEquals(Action.NONE, WorkProfileTrigger.action(profilePaused = false, isOn = false, ownsMode = true))
    }
}
