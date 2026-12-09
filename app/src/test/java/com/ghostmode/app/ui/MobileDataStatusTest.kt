package com.ghostmode.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MobileDataStatusTest {

    @Test
    fun aWorkingMobileConnectionWins() {
        assertEquals(MobileDataStatus.ACTIVE, status(cellularActive = true, onWifi = false, dataOn = true))
    }

    @Test
    fun aMobileConnectionNextToWifiIsAvailable() {
        assertEquals(MobileDataStatus.STANDBY_WIFI, status(cellularStandby = true, onWifi = true, dataOn = true))
    }

    @Test
    fun onWifiWithMobileDataSwitchedOn_isNotReportedAsNotConnected() {
        assertEquals(MobileDataStatus.SWITCHED_ON_WIFI, status(onWifi = true, dataOn = true))
    }

    @Test
    fun mobileDataSwitchedOff_orNoWifi_isNotConnected() {
        assertEquals(MobileDataStatus.UNAVAILABLE, status(onWifi = true, dataOn = false))
        assertEquals(MobileDataStatus.UNAVAILABLE, status(onWifi = false, dataOn = true))
    }

    private fun status(
        cellularActive: Boolean = false,
        cellularStandby: Boolean = false,
        onWifi: Boolean,
        dataOn: Boolean
    ) = mobileDataStatus(cellularActive, cellularStandby, onWifi, dataOn)
}
