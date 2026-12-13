package com.ghostmode.app.data

import com.ghostmode.app.scheduling.ScheduleWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostStateRepositoryTest {

    private var now = 1_000_000L
    private val store = InMemoryStore()
    private val repository = GhostStateRepository(store) { now }

    private fun snapshot(bootCount: Int = 3) = AppliedSnapshot(
        presetId = BuiltInPresets.ID_STOCK_PIXEL,
        offCommands = listOf("cmd phone ims enable -s 0"),
        slots = listOf(0),
        settingsOriginals = mapOf("global/preferred_network_mode" to "33", "global/volte_vt_enabled" to null),
        disabledPackages = listOf("com.example.ims"),
        bootCount = bootCount,
        appliedAtMs = 1_000_000L
    )

    @Test
    fun callsConfirmedBlocked_isOffByDefaultAndSurvivesTurningOff() {
        assertFalse(repository.callsConfirmedBlocked())
        repository.setCallsConfirmedBlocked(true)
        repository.markOn(snapshot())
        repository.markOff()
        assertTrue(GhostStateRepository(store) { now }.callsConfirmedBlocked())
    }

    @Test
    fun unbindRetried_isOffByDefaultAndPersists() {
        assertFalse(repository.unbindRetried())
        repository.setUnbindRetried(true)
        assertTrue(GhostStateRepository(store) { now }.unbindRetried())
    }

    @Test
    fun markOn_thenOff_recordsOneClosedSession() {
        repository.markOn(snapshot())
        now += 60_000L
        repository.markOff()

        assertFalse(repository.isOn.value)
        assertNull(repository.appliedSnapshot.value)
        assertEquals(listOf(GhostSession(1_000_000L, 1_060_000L)), repository.sessions.value)
    }

    @Test
    fun reapply_keepsSessionStartAndDoesNotOpenSecondSession() {
        repository.markOn(snapshot(bootCount = 3))
        val since = repository.isOnTimestampMs.value
        now += 5_000L
        repository.markOn(snapshot(bootCount = 4))

        assertEquals(since, repository.isOnTimestampMs.value)
        assertEquals(1, repository.sessions.value.size)
        assertEquals(4, repository.appliedSnapshot.value?.bootCount)
    }

    @Test
    fun markOff_clearsTimer() {
        repository.markOn(snapshot())
        repository.setTimerFireAtMs(now + 1000)
        repository.markOff()

        assertEquals(GhostStateRepository.NONE, repository.timerFireAtMs.value)
    }

    @Test
    fun stateSurvivesReload() {
        repository.markOn(snapshot())
        repository.setSavedNetworkMask(1, "0101")
        repository.saveSchedule(ScheduleEntry(ScheduleEntry.NEW_ID, 22 * 60, 7 * 60, ScheduleWindow.WEEKDAYS))
        repository.setSimSlotMode(SimSlotMode.SIM_2)

        val reloaded = GhostStateRepository(store) { now }

        assertTrue(reloaded.isOn.value)
        assertEquals(snapshot(), reloaded.appliedSnapshot.value)
        assertEquals("0101", reloaded.getSavedNetworkMask(1))
        assertTrue(reloaded.scheduleEnabled.value)
        assertEquals(listOf(ScheduleEntry(1, 22 * 60, 7 * 60, ScheduleWindow.WEEKDAYS)), reloaded.schedules.value)
        assertEquals(SimSlotMode.SIM_2, reloaded.simSlotMode.value)
        assertEquals(1, reloaded.sessions.value.size)
    }

    @Test
    fun schedules_singleWindowFrom02x_becomesFirstEntry() {
        store.edit {
            putBoolean("schedule_enabled", true)
            putInt("schedule_start_minute", 23 * 60)
            putInt("schedule_end_minute", 7 * 60)
            putInt("schedule_days", ScheduleWindow.WEEKEND)
        }

        val migrated = GhostStateRepository(store) { now }

        assertEquals(listOf(ScheduleEntry(1, 23 * 60, 7 * 60, ScheduleWindow.WEEKEND, enabled = true)), migrated.schedules.value)
        assertTrue(migrated.scheduleEnabled.value)
    }

    @Test
    fun schedules_turnedOffIn02x_stayOff() {
        store.edit {
            putBoolean("schedule_enabled", false)
            putInt("schedule_start_minute", 23 * 60)
            putInt("schedule_end_minute", 7 * 60)
        }

        val migrated = GhostStateRepository(store) { now }

        assertEquals(1, migrated.schedules.value.size)
        assertFalse(migrated.schedules.value.single().enabled)
        assertFalse(migrated.scheduleEnabled.value)
    }

    @Test
    fun schedules_neverUsed_startEmpty() {
        assertTrue(repository.schedules.value.isEmpty())
        assertFalse(repository.scheduleEnabled.value)
    }

    @Test
    fun schedules_addReplaceDelete() {
        val first = repository.saveSchedule(ScheduleEntry(ScheduleEntry.NEW_ID, 8 * 60, 12 * 60, ScheduleWindow.WEEKDAYS))
        val second = repository.saveSchedule(ScheduleEntry(ScheduleEntry.NEW_ID, 13 * 60, 20 * 60, ScheduleWindow.WEEKDAYS))
        assertEquals(listOf(1, 2), repository.schedules.value.map { it.id })

        repository.saveSchedule(first.copy(enabled = false))
        assertTrue(repository.scheduleEnabled.value)
        repository.saveSchedule(second.copy(enabled = false))
        assertFalse(repository.scheduleEnabled.value)

        repository.deleteSchedule(first.id)
        assertEquals(listOf(2), repository.schedules.value.map { it.id })
        // A new window gets the id after the highest one.
        assertEquals(3, repository.saveSchedule(ScheduleEntry(ScheduleEntry.NEW_ID, 1, 2)).id)
    }

    @Test
    fun automation_isOffByDefaultAndPersists() {
        assertFalse(repository.automationEnabled.value)
        repository.setAutomationEnabled(true)
        assertTrue(GhostStateRepository(store) { now }.automationEnabled.value)
    }

    @Test
    fun workProfileTrigger_isOffByDefaultAndPersists() {
        assertFalse(repository.workProfileTriggerEnabled.value)
        repository.setWorkProfileTriggerEnabled(true)
        assertTrue(GhostStateRepository(store) { now }.workProfileTriggerEnabled.value)
    }

    @Test
    fun workProfileOwnsMode_isClearedWhenTheModeTurnsOff() {
        repository.markOn(snapshot())
        repository.setWorkProfileOwnsMode(true)
        assertTrue(GhostStateRepository(store) { now }.workProfileOwnsMode.value)
        repository.markOff()
        assertFalse(repository.workProfileOwnsMode.value)
        assertFalse(GhostStateRepository(store) { now }.workProfileOwnsMode.value)
    }

    @Test
    fun log_isCappedAndClearable() {
        repeat(GhostStateRepository.LOG_CAPACITY + 10) { index ->
            repository.appendLog(CommandLogEntry(index.toLong(), "cmd $index", "", "", 0))
        }
        assertEquals(GhostStateRepository.LOG_CAPACITY, repository.logEntries.value.size)
        assertEquals("cmd 10", repository.logEntries.value.first().command)

        repository.clearLog()
        assertTrue(repository.logEntries.value.isEmpty())
    }

    @Test
    fun imsUnbind_isAllowedByDefault() {
        assertEquals(ImsUnbindPolicy.ALLOWED, GhostStateRepository(InMemoryStore()).imsUnbindPolicy.value)
    }

    @Test
    fun imsUnbind_blockFrom026To031_becomesAQuestion() {
        val store = InMemoryStore()
        store.edit { putBoolean("ims_unbind_blocked", true) }

        val repo = GhostStateRepository(store)
        assertEquals(ImsUnbindPolicy.ASK, repo.imsUnbindPolicy.value)

        repo.setImsUnbindPolicy(ImsUnbindPolicy.ALLOWED)
        assertEquals(ImsUnbindPolicy.ALLOWED, GhostStateRepository(store).imsUnbindPolicy.value)
    }

    @Test
    fun restartAdvice_survivesTheApp_andIsClearedWhenTurnedOff() {
        val store = InMemoryStore()
        val repo = GhostStateRepository(store)

        repo.setRestartAdvice(RestartAdvice(RestartHint.VOLTE_FORCED, 3))
        assertEquals(RestartAdvice(RestartHint.VOLTE_FORCED, 3), GhostStateRepository(store).restartAdvice.value)

        repo.markOff()
        assertEquals(RestartAdvice.NONE, GhostStateRepository(store).restartAdvice.value)
    }

    @Test
    fun restartHint_storedByOlderVersions_isStillRead() {
        // 0.3.6 and earlier stored "NEEDED" for what is now VOLTE_FORCED (#36).
        assertEquals(RestartHint.VOLTE_FORCED, RestartHint.fromStorage("NEEDED"))
        assertEquals(RestartHint.NONE, RestartHint.fromStorage(null))
    }

    @Test
    fun detectedPreset_isPickedOnlyOnAFreshInstall() {
        repository.selectDetectedPresetOnFreshInstall(isFreshInstall = false) { BuiltInPresets.ID_SAMSUNG_ONE_UI }
        assertEquals(BuiltInPresets.DEFAULT_ID, repository.activePresetId.value)

        repository.selectDetectedPresetOnFreshInstall(isFreshInstall = true) { BuiltInPresets.ID_SAMSUNG_ONE_UI }
        assertEquals(BuiltInPresets.ID_SAMSUNG_ONE_UI, repository.activePresetId.value)
        assertEquals(BuiltInPresets.ID_SAMSUNG_ONE_UI, GhostStateRepository(store) { now }.activePresetId.value)
    }

    @Test
    fun detectedPreset_neverReplacesAChosenPresetOrARunningMode() {
        repository.setActivePresetId(BuiltInPresets.ID_UNIVERSAL)
        repository.selectDetectedPresetOnFreshInstall(isFreshInstall = true) { BuiltInPresets.ID_SAMSUNG_ONE_UI }
        assertEquals(BuiltInPresets.ID_UNIVERSAL, repository.activePresetId.value)

        val running = GhostStateRepository(InMemoryStore()) { now }
        running.markOn(snapshot())
        running.selectDetectedPresetOnFreshInstall(isFreshInstall = true) { BuiltInPresets.ID_SAMSUNG_ONE_UI }
        assertEquals(BuiltInPresets.DEFAULT_ID, running.activePresetId.value)
    }

    @Test
    fun pendingRestoreCommands_surviveARestartUntilCleared() {
        repository.markOn(snapshot())
        repository.markOff(listOf("pm enable com.example.ims"))
        assertEquals(listOf("pm enable com.example.ims"), GhostStateRepository(store) { now }.pendingRestoreCommands.value)

        repository.setPendingRestoreCommands(emptyList())
        assertTrue(GhostStateRepository(store) { now }.pendingRestoreCommands.value.isEmpty())
    }
}
