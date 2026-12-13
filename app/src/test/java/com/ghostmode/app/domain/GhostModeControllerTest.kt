package com.ghostmode.app.domain

import com.ghostmode.app.data.BuiltInPresets
import com.ghostmode.app.data.GhostStateRepository
import com.ghostmode.app.data.ImsUnbindPolicy
import com.ghostmode.app.data.InMemoryStore
import com.ghostmode.app.data.KeyValueStore
import com.ghostmode.app.data.PresetRepository
import com.ghostmode.app.data.RestartHint
import com.ghostmode.app.data.SimSlotMode
import com.ghostmode.app.shell.CommandResult
import com.ghostmode.app.shell.ShellExecutor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Scriptable shell: the most recently added matching rule answers; anything else succeeds with empty output. */
class FakeShell : ShellExecutor {
    val executed = mutableListOf<String>()
    var ready = true
    var gate: CompletableDeferred<Unit>? = null
    private val rules = mutableListOf<Pair<Regex, (String) -> CommandResult>>()

    override val readiness: StateFlow<Boolean> = MutableStateFlow(true)

    override suspend fun awaitReady(timeoutMs: Long): Boolean = ready

    /** Like [on], but the output is computed on every call (for state that changes mid-test). */
    fun onDynamic(pattern: String, stdout: () -> String) {
        rules += Regex(pattern) to { command -> CommandResult(command, stdout(), "", 0) }
    }

    fun on(pattern: String, stdout: String = "", exitCode: Int = 0) {
        rules += Regex(pattern) to { command -> CommandResult(command, stdout, "", exitCode) }
    }

    fun onOnce(pattern: String, stdout: String = "", exitCode: Int = 0) {
        var firstCall = true
        rules += Regex(pattern) to { command ->
            val result = CommandResult(command, stdout, "", if (firstCall) exitCode else 0)
            firstCall = false
            result
        }
    }

    override suspend fun execute(command: String): CommandResult {
        gate?.await()
        executed += command
        return rules.lastOrNull { (regex, _) -> regex.containsMatchIn(command) }?.second?.invoke(command)
            ?: CommandResult(command, "", "", 0)
    }

    fun executedMatching(pattern: String): List<String> = executed.filter { Regex(pattern).containsMatchIn(it) }
}

class GhostModeControllerTest {

    private lateinit var shell: FakeShell
    private lateinit var store: KeyValueStore
    private lateinit var state: GhostStateRepository
    private lateinit var presets: PresetRepository
    private var bootCount = 7
    private lateinit var controller: GhostModeController

    @Before
    fun setUp() {
        shell = FakeShell()
        store = InMemoryStore()
        state = GhostStateRepository(store)
        presets = PresetRepository(InMemoryStore())
        controller = GhostModeController(shell, presets, state, bootCount = { bootCount })
        shell.on("get-allowed-network-types", stdout = ORIGINAL_MASK)
    }

    @Test
    fun turnOn_marksOnAndStoresSnapshot() = runTest {
        val outcome = controller.turnOn()

        assertTrue(outcome is TurnOutcome.Success)
        assertTrue(state.isOn.value)
        val snapshot = state.appliedSnapshot.value
        assertNotNull(snapshot)
        snapshot!!
        assertEquals(BuiltInPresets.DEFAULT_ID, snapshot.presetId)
        assertEquals(listOf(0, 1), snapshot.slots)
        assertEquals(7, snapshot.bootCount)
        assertEquals(ORIGINAL_MASK, state.getSavedNetworkMask(0))
    }

    @Test
    fun turnOn_whenBackendMissing_changesNothing() = runTest {
        shell.ready = false

        val outcome = controller.turnOn()

        assertEquals(TurnOutcome.Failure(FailureReason.NOT_READY), outcome)
        assertFalse(state.isOn.value)
        assertTrue(shell.executed.isEmpty())
    }

    @Test
    fun turnOn_whenEveryCommandFails_staysOff() = runTest {
        shell.on(".*", exitCode = 1)

        val outcome = controller.turnOn()

        assertTrue(outcome is TurnOutcome.Failure)
        assertEquals(FailureReason.ALL_COMMANDS_FAILED, (outcome as TurnOutcome.Failure).reason)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
    }

    @Test
    fun turnOn_withSomeFailures_isPartial() = runTest {
        shell.on("ims disable", exitCode = 1)

        val outcome = controller.turnOn()

        assertTrue(outcome is TurnOutcome.Partial)
        assertTrue(state.isOn.value)
    }

    @Test
    fun turnOn_sim2_targetsOnlySlot1() = runTest {
        state.setSimSlotMode(SimSlotMode.SIM_2)
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)

        controller.turnOn()

        val imsCommands = shell.executedMatching("ims disable")
        assertEquals(listOf("cmd phone ims disable -s 1"), imsCommands)
    }

    @Test
    fun turnOn_bothSims_skipsSlotWithoutSimCard() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        val singleSim = GhostModeController(shell, presets, state, activeSlots = { setOf(0) })

        val outcome = singleSim.turnOn()

        assertTrue(outcome is TurnOutcome.Success)
        assertTrue(shell.executedMatching("-s 1").isEmpty())
        assertEquals(listOf(0), state.appliedSnapshot.value?.slots)
    }

    @Test
    fun turnOn_unknownSimState_keepsSelection() = runTest {
        val unknown = GhostModeController(shell, presets, state, activeSlots = { emptySet() })

        unknown.turnOn()

        assertEquals(listOf(0, 1), state.appliedSnapshot.value?.slots)
    }

    @Test
    fun turnOff_partialRestore_turnsOffAndQueuesFailedCommand() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        controller.turnOn()
        val snapshot = state.appliedSnapshot.value
        assertNotNull(snapshot)
        shell.executed.clear()
        shell.onOnce("set-allowed-network-types-for-users -s 1", exitCode = 1)

        val outcome = controller.turnOff()

        assertTrue(outcome is TurnOutcome.Partial)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
        assertEquals(1, state.pendingRestoreCommands.value.size)
        assertTrue(state.pendingRestoreCommands.value.single().contains("set-allowed-network-types-for-users -s 1"))
        assertTrue(shell.executed.any { it.contains("set-allowed-network-types-for-users -s 0") })
        assertTrue(shell.executed.any { it.contains("set-allowed-network-types-for-users -s 1") })

        // Only the failed, already-resolved command is retried.
        shell.executed.clear()
        val retry = controller.retryRestore()

        assertTrue(retry is TurnOutcome.Success)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
        assertTrue(state.pendingRestoreCommands.value.isEmpty())
        assertEquals(1, shell.executed.size)
    }

    @Test
    fun turnOff_settingsRestoreFailure_turnsOffAndRetriesOriginalValue() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        controller.turnOn()
        val snapshot = state.appliedSnapshot.value
        assertNotNull(snapshot)
        assertEquals("0", snapshot?.settingsOriginals?.get("system/voicecall_type"))

        shell.onOnce("settings put system voicecall_type", exitCode = 1)
        val firstAttempt = controller.turnOff()

        assertTrue(firstAttempt is TurnOutcome.Partial)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
        assertEquals(listOf("settings put system voicecall_type 0"), state.pendingRestoreCommands.value)
        assertTrue(shell.executed.any { it == "settings put system voicecall_type 0" })

        val retry = controller.retryRestore()

        assertTrue(retry is TurnOutcome.Success)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
        assertTrue(state.pendingRestoreCommands.value.isEmpty())
    }


    @Test
    fun turnOff_permanentRestoreFailure_doesNotKeepModeOn_andCanBeRetriedLater() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        controller.turnOn()
        shell.executed.clear()
        shell.on("set-allowed-network-types-for-users -s 1", exitCode = 255)

        val outcome = controller.turnOff()

        assertTrue(outcome is TurnOutcome.Partial)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
        assertEquals(1, state.pendingRestoreCommands.value.size)

        val retry = controller.retryRestore()
        assertTrue(retry is TurnOutcome.Partial)
        assertFalse(state.isOn.value)
        assertEquals(1, state.pendingRestoreCommands.value.size)
    }

    @Test
    fun pendingRestore_blocksTurningOnUntilDismissed() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        controller.turnOn()
        shell.on("set-allowed-network-types-for-users -s 1", exitCode = 255)
        controller.turnOff()
        assertEquals(1, state.pendingRestoreCommands.value.size)

        val blocked = controller.turnOn()

        assertEquals(FailureReason.PENDING_RESTORE, (blocked as TurnOutcome.Failure).reason)
        assertFalse(state.isOn.value)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_RESTORE_PENDING })

        controller.dismissPendingRestore()

        assertTrue(state.pendingRestoreCommands.value.isEmpty())
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_RESTORE_DISMISSED })
        assertFalse(controller.turnOn() is TurnOutcome.Failure)
        assertTrue(state.isOn.value)
    }

    @Test
    fun turnOff_emptyRestorePlan_isSuccessfulNoOp() = runTest {
        val preset = presets.saveCustomPreset(
            com.ghostmode.app.data.Preset(
                id = "",
                title = "No-op restore",
                description = "",
                onCommands = listOf("cmd test enable"),
                offCommands = emptyList(),
                networkMaskCaptureCommand = null,
                isBuiltIn = false
            )
        )
        state.setActivePresetId(preset.id)
        assertTrue(controller.turnOn() is TurnOutcome.Success)
        assertTrue(state.isOn.value)
        assertNotNull(state.appliedSnapshot.value)

        val outcome = controller.turnOff()

        assertTrue(outcome is TurnOutcome.Success)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
    }

    @Test
    fun turnOff_restoresCapturedMaskPerSlot() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        controller.turnOn()
        shell.executed.clear()

        val outcome = controller.turnOff()

        assertTrue(outcome is TurnOutcome.Success)
        assertFalse(state.isOn.value)
        assertNull(state.appliedSnapshot.value)
        assertEquals(
            listOf(
                "cmd phone set-allowed-network-types-for-users -s 0 $ORIGINAL_MASK",
                "cmd phone set-allowed-network-types-for-users -s 1 $ORIGINAL_MASK"
            ),
            shell.executedMatching("set-allowed-network-types")
        )
    }

    @Test
    fun turnOff_usesAppliedPreset_evenIfSelectionChangedAfterwards() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        controller.turnOn()
        markImsDisabledByAnOlderVersion()
        // Simulates state written by an old version / another component while the mode is on.
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        state.setSimSlotMode(SimSlotMode.SIM_1)
        shell.executed.clear()

        controller.turnOff()

        assertTrue(shell.executed.contains("pm enable ${BuiltInPresets.SAMSUNG_IMS_PACKAGE}"))
        assertTrue(shell.executed.any { it.startsWith("settings put global volte_vt_enabled") })
        assertEquals(2, shell.executedMatching("set-allowed-network-types").size)
    }

    @Test
    fun settingsKeys_areRestoredToOriginalValues() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get global preferred_network_mode", stdout = "33\n")
        shell.on("settings get global preferred_network_mode2", stdout = "null\n")
        shell.on("settings get global volte_vt_enabled", stdout = "0\n")
        controller.turnOn()
        shell.executed.clear()

        controller.turnOff()

        assertTrue(shell.executed.contains("settings put global preferred_network_mode 33"))
        assertTrue(shell.executed.contains("settings delete global preferred_network_mode2"))
        // VoLTE was disabled by the user before: it must stay disabled.
        assertTrue(shell.executed.contains("settings put global volte_vt_enabled 0"))
        assertFalse(shell.executed.any { it.contains(BuiltInPresets.NETWORK_MODE_RESTORE_FALLBACK) && it.contains("preferred_network_mode ") })
    }

    @Test
    fun perModemSetting_keepsItsFormat() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get global preferred_network_mode$", stdout = "26,26")

        controller.turnOn()

        assertTrue(shell.executed.contains("settings put global preferred_network_mode 11,11"))
        shell.executed.clear()
        controller.turnOff()
        assertTrue(shell.executed.contains("settings put global preferred_network_mode 26,26"))
    }

    @Test
    fun samsung_usesPerSimSwitches_onlyForSelectedSlots() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        state.setSimSlotMode(SimSlotMode.SIM_2)

        controller.turnOn()

        assertEquals(listOf("settings put system voicecall_type2 1"), shell.executedMatching("put system voicecall_type"))
        assertEquals(listOf("settings put system videocall_type2 1"), shell.executedMatching("put system videocall_type"))
        assertEquals(listOf("settings put system wifi_call_enable2 0"), shell.executedMatching("put system wifi_call_enable"))
    }

    @Test
    fun samsung_switchesGoFirst_andAreRestored() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type$", stdout = "0")
        shell.on("settings get system wifi_call_enable1", stdout = "1")

        controller.turnOn()
        assertTrue(shell.executed.indexOf("settings put system voicecall_type 1") <
            shell.executed.indexOf("cmd phone ims disable -s 0"))
        shell.executed.clear()
        controller.turnOff()

        assertTrue(shell.executed.contains("settings put system voicecall_type 0"))
        assertTrue(shell.executed.contains("settings put system wifi_call_enable1 1"))
    }

    @Test
    fun samsung_volteSwitchNeverSet_isTurnedBackOnInsteadOfDeleted() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type$", stdout = "null")
        controller.turnOn()
        shell.executed.clear()

        controller.turnOff()

        assertTrue(shell.executed.contains("settings put system voicecall_type 0"))
        assertTrue(shell.executedMatching("settings delete system voicecall_type").isEmpty())
    }

    @Test
    fun turnOn_whenCarrierForcesVolteBack_warns() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")

        val outcome = controller.turnOn()

        assertTrue(state.isOn.value)
        assertTrue(outcome is TurnOutcome.Partial && outcome.volteForcedOn)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_VOLTE_FORCED })
    }

    @Test
    fun turnOn_volteForced_neverCrashesOrDisablesIms() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("pidof", stdout = "1234")

        controller.turnOn()

        assertTrue(shell.executedMatching("am crash").isEmpty())
        assertTrue(shell.executedMatching("pm disable-user").isEmpty())
        assertTrue(state.isOn.value)
    }

    @Test
    fun turnOn_savesStateBeforeTheVolteCheck() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        var onWhenChecked = false
        shell.onDynamic("settings get system voicecall_type") {
            onWhenChecked = state.isOn.value
            "1"
        }

        controller.turnOn()

        // The last read is the VoLTE check; a reboot during its wait must not lose the snapshot.
        assertTrue(onWhenChecked)
        assertNotNull(state.appliedSnapshot.value)
    }

    @Test
    fun turnOn_volteForced_unbindsCarrierImsService() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -c", stdout = BuiltInPresets.SAMSUNG_IMS_PACKAGE)
        shell.on("set-ims-service", stdout = "true")

        val outcome = controller.turnOn()

        assertTrue(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertTrue(outcome is TurnOutcome.Success)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_IMS_UNBOUND })
    }

    @Test
    fun turnOn_volteForced_alreadyUnbound_isSuccess() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -c", stdout = BuiltInPresets.NO_IMS_SERVICE)

        val outcome = controller.turnOn()

        assertTrue(shell.executedMatching("set-ims-service").isEmpty())
        assertTrue(shell.executedMatching("pm disable-user ${BuiltInPresets.NO_IMS_SERVICE}").isEmpty())
        assertTrue(outcome is TurnOutcome.Success)
    }

    @Test
    fun turnOn_volteForced_deviceBoundIms_warnsCallsMayComeThrough() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -d", stdout = BuiltInPresets.SAMSUNG_IMS_PACKAGE)

        val outcome = controller.turnOn()

        assertTrue(shell.executedMatching("set-ims-service").isEmpty())
        assertTrue(outcome is TurnOutcome.Partial && outcome.volteForcedOn)
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_IMS_UNBIND_FAILED })
    }

    @Test
    fun turnOff_samsungImsDisabledByAnOlderVersion_isEnabledBeforeRebinding() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        controller.turnOn()
        markImsDisabledByAnOlderVersion()
        shell.executed.clear()

        controller.turnOff()

        val enable = shell.executed.indexOf("pm enable ${BuiltInPresets.SAMSUNG_IMS_PACKAGE}")
        val rebind = shell.executed.indexOf("cmd phone ims clear-ims-service-override -s 0 || true")
        assertTrue(enable in 0 until rebind)
    }

    /** What 0.3.6 and earlier saved after disabling Samsung's IMS app (#36). */
    private fun markImsDisabledByAnOlderVersion() {
        val snapshot = checkNotNull(state.appliedSnapshot.value)
        state.markOn(snapshot.copy(disabledPackages = listOf(BuiltInPresets.SAMSUNG_IMS_PACKAGE)))
    }

    private fun carrierForcesVolteWithCarrierBoundIms() {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -c", stdout = BuiltInPresets.SAMSUNG_IMS_PACKAGE)
        shell.on("set-ims-service", stdout = "true")
    }

    @Test
    fun unbinding_noRestartInBetween_keepsUnbinding_andAsksForACallCheck() = runTest {
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        controller.turnOff()
        shell.executed.clear()

        val outcome = controller.turnOn()

        assertEquals(ImsUnbindPolicy.ALLOWED, state.imsUnbindPolicy.value)
        assertTrue(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertTrue(outcome is TurnOutcome.Success)
        assertEquals(RestartHint.CHECK_CALLS, controller.restartHint())
    }

    @Test
    fun unbinding_restartWhileUnbound_asksBeforeUnbindingAgain() = runTest {
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()

        bootCount++
        controller.turnOff()
        shell.executed.clear()
        val outcome = controller.turnOn()

        assertEquals(ImsUnbindPolicy.ASK, state.imsUnbindPolicy.value)
        assertTrue(shell.executedMatching("set-ims-service").isEmpty())
        assertTrue(outcome is TurnOutcome.Partial && outcome.volteForcedOn)
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_IMS_UNBIND_ASK })
    }

    @Test
    fun unbinding_userRestartedThePhone_unbindsAgain() = runTest {
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        bootCount++
        controller.checkRebootWhileUnbound()

        controller.answerRebootQuestion(restartedByUser = true)
        controller.turnOff()
        shell.executed.clear()
        val outcome = controller.turnOn()

        assertEquals(ImsUnbindPolicy.ALLOWED, state.imsUnbindPolicy.value)
        assertTrue(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertTrue(outcome is TurnOutcome.Success)
    }

    @Test
    fun unbinding_phoneRestartedByItself_isNeverRetried() = runTest {
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        bootCount++
        controller.checkRebootWhileUnbound()

        controller.answerRebootQuestion(restartedByUser = false)
        controller.turnOff()
        shell.executed.clear()
        val outcome = controller.turnOn()

        assertEquals(ImsUnbindPolicy.BLOCKED, state.imsUnbindPolicy.value)
        assertTrue(shell.executedMatching("set-ims-service").isEmpty())
        assertTrue(outcome is TurnOutcome.Partial && outcome.volteForcedOn)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_IMS_UNBIND_BLOCKED })
    }

    @Test
    fun unbinding_userTakesBackByItself_unbindsOnTheRetry() = runTest {
        // #7: a "by itself" answer used to switch the unbinding off for good.
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        bootCount++
        controller.checkRebootWhileUnbound()
        controller.answerRebootQuestion(restartedByUser = false)
        controller.turnOff()
        controller.turnOn()
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())
        shell.executed.clear()

        controller.allowUnbindingAgain()
        val outcome = controller.reapply()

        assertEquals(ImsUnbindPolicy.ALLOWED, state.imsUnbindPolicy.value)
        assertTrue(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertTrue(outcome is TurnOutcome.Success)
        assertEquals(RestartHint.CHECK_CALLS, controller.restartHint())
    }

    @Test
    fun unbinding_byItselfAgainAfterTheRetry_isBlockedForGood() = runTest {
        // #7: on a Galaxy Z Fold the phone did restart by itself again about 10 s after "Try again".
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        bootCount++
        controller.checkRebootWhileUnbound()
        controller.answerRebootQuestion(restartedByUser = false)
        controller.allowUnbindingAgain()
        controller.reapply()
        bootCount++
        controller.checkRebootWhileUnbound()
        assertEquals(ImsUnbindPolicy.ASK, state.imsUnbindPolicy.value)

        controller.answerRebootQuestion(restartedByUser = false)
        assertEquals(ImsUnbindPolicy.BLOCKED_FOR_GOOD, state.imsUnbindPolicy.value)

        controller.allowUnbindingAgain()
        controller.turnOff()
        shell.executed.clear()
        controller.turnOn()

        assertEquals(ImsUnbindPolicy.BLOCKED_FOR_GOOD, state.imsUnbindPolicy.value)
        assertFalse(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())
    }

    @Test
    fun unbinding_firstByItself_canStillBeTakenBack() = runTest {
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        bootCount++
        controller.checkRebootWhileUnbound()

        controller.answerRebootQuestion(restartedByUser = false)

        assertEquals(ImsUnbindPolicy.BLOCKED, state.imsUnbindPolicy.value)
        assertFalse(state.unbindRetried())
    }

    @Test
    fun callCheck_confirmedBlocked_isHiddenNowAndNotAskedAgain() = runTest {
        // #21: the call check card had no way to go away once calls were confirmed blocked.
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        assertEquals(RestartHint.CHECK_CALLS, controller.restartHint())

        controller.confirmCallsBlocked()
        assertEquals(RestartHint.NONE, controller.restartHint())

        controller.turnOff()
        shell.executed.clear()
        val outcome = controller.turnOn()

        assertTrue(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertTrue(outcome is TurnOutcome.Success)
        assertEquals(RestartHint.NONE, controller.restartHint())
    }

    @Test
    fun callCheck_confirmed_stillWarnsWhenUnbindingIsOff() = runTest {
        carrierForcesVolteWithCarrierBoundIms()
        controller.turnOn()
        controller.confirmCallsBlocked()
        bootCount++
        controller.checkRebootWhileUnbound()
        controller.turnOff()

        controller.turnOn()

        assertEquals(ImsUnbindPolicy.ASK, state.imsUnbindPolicy.value)
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())
    }

    @Test
    fun turnOn_pidofFindsNothing_stillUnbinds() = runTest {
        // #21: 0.3.2 took an empty pidof for "stopped" and skipped the unbinding that worked in 0.2.6.
        carrierForcesVolteWithCarrierBoundIms()
        shell.on("pidof", exitCode = 1)

        val outcome = controller.turnOn()

        assertTrue(shell.executed.contains("cmd phone ims set-ims-service -s 0 -c -f 0,1 none"))
        assertTrue(outcome is TurnOutcome.Success)
        assertEquals(RestartHint.CHECK_CALLS, controller.restartHint())
        assertTrue(state.logEntries.value.none { it.stdout == GhostModeController.NOTE_IMS_NOT_RUNNING })
    }

    @Test
    fun reapplyAfterTheRestart_customPresetDisablingIms_imsServiceGone_asksForNothing() = runTest {
        // Only a custom preset can still disable Samsung's IMS app (#36). IMS bound by the device:
        // no unbinding possible, so it takes a restart with the app disabled.
        val samsung = checkNotNull(presets.getPreset(BuiltInPresets.ID_SAMSUNG_ONE_UI))
        val custom = presets.saveCustomPreset(
            samsung.copy(
                isBuiltIn = false,
                onCommands = samsung.onCommands + "pm disable-user --user 0 ${BuiltInPresets.SAMSUNG_IMS_PACKAGE} || true"
            )
        )
        state.setActivePresetId(custom.id)
        shell.on("pm disable-user", stdout = "new state: disabled-user")
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -d", stdout = BuiltInPresets.SAMSUNG_IMS_PACKAGE)
        shell.on("pidof", exitCode = 1)
        controller.turnOn()
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())

        bootCount++
        val outcome = controller.reapply()

        assertTrue(outcome is TurnOutcome.Success)
        assertEquals(RestartHint.NONE, controller.restartHint())
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_IMS_NOT_RUNNING })
    }

    @Test
    fun reapplyAfterTheRestart_deviceBoundIms_stillWarns() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -d", stdout = BuiltInPresets.SAMSUNG_IMS_PACKAGE)
        controller.turnOn()

        bootCount++
        val outcome = controller.reapply()

        assertTrue(outcome is TurnOutcome.Partial && outcome.volteForcedOn)
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())
    }

    @Test
    fun restartHint_lastsUntilTheRestartOrTurningOff() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "0")
        shell.on("get-ims-service -s 0 -d", stdout = BuiltInPresets.SAMSUNG_IMS_PACKAGE)
        controller.turnOn()
        assertEquals(RestartHint.VOLTE_FORCED, controller.restartHint())

        bootCount++
        assertEquals(RestartHint.NONE, controller.restartHint())

        bootCount--
        controller.turnOff()
        assertEquals(RestartHint.NONE, controller.restartHint())
    }

    @Test
    fun turnOn_whenVolteSwitchSticks_isSuccess() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get system voicecall_type", stdout = "1")

        assertTrue(controller.turnOn() is TurnOutcome.Success)
    }

    @Test
    fun log_hidesPersonalDataAndUnrelatedPackages() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_ONEPLUS)
        shell.on("pm list packages -d", stdout = "package:com.bank.secret\npackage:org.codeaurora.ims\n")
        shell.on("ims disable", stdout = "failed for +79991234567")

        controller.turnOn()

        val log = state.logEntries.value.joinToString { it.command + it.stdout + it.stderr }
        assertFalse("com.bank.secret" in log)
        assertFalse("79991234567" in log)
        assertTrue("org.codeaurora.ims" in log)
    }

    @Test
    fun samsung_sendsNoProtectedBroadcast() = runTest {
        // CARRIER_CONFIG_CHANGED is protected: uid 2000 gets a SecurityException on every toggle.
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)

        controller.turnOn()
        controller.turnOff()

        assertTrue(shell.executedMatching("am broadcast").isEmpty())
    }

    @Test
    fun discoveredImsPackage_isDisabledAndReEnabled() = runTest {
        shell.on("get-ims-service -s 0 -d", stdout = "com.shannon.imsservice\n")
        shell.on("pm list packages -d", stdout = "package:com.example.disabled\n")
        shell.on("pm disable-user", stdout = "Package com.shannon.imsservice new state: disabled-user")
        controller.turnOn()

        assertTrue(shell.executed.contains("pm disable-user --user 0 com.shannon.imsservice || true"))
        assertEquals(listOf("com.shannon.imsservice"), state.appliedSnapshot.value?.disabledPackages)

        shell.executed.clear()
        controller.turnOff()

        assertEquals("pm enable com.shannon.imsservice", shell.executed.first())
    }

    @Test
    fun turnOn_whenNoImsPackageCouldBeDisabled_warnsImsStillActive() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_ONEPLUS)
        // `|| true` keeps the exit code at 0 even though the package manager refused.
        shell.on("pm disable-user", stdout = "")

        val outcome = controller.turnOn()

        assertTrue(state.isOn.value)
        assertTrue(outcome is TurnOutcome.Partial && outcome.imsStillActive)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_IMS_NOT_DISABLED })
    }

    @Test
    fun samsung_neverDisablesImsPackages() = runTest {
        // #36: a Galaxy S23 Ultra restarted in a loop with Samsung's IMS app disabled, even after uninstalling.
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("get-ims-service -s 0 -d", stdout = "${BuiltInPresets.SAMSUNG_IMS_PACKAGE}\n")
        shell.on("get-ims-service -s 1 -d", stdout = "com.samsung.ims.next\n")
        shell.on("pm disable-user", stdout = "new state: disabled-user")

        val outcome = controller.turnOn()

        assertTrue(outcome is TurnOutcome.Success)
        assertTrue(shell.executedMatching("pm disable-user").isEmpty())
    }

    @Test
    fun universal_onSamsung_leavesSamsungImsEnabled() = runTest {
        shell.on("get-ims-service -s 0 -c", stdout = "${BuiltInPresets.SAMSUNG_IMS_PACKAGE}\n")
        shell.on("get-ims-service -s 1 -d", stdout = "com.shannon.imsservice\n")
        shell.on("pm disable-user", stdout = "new state: disabled-user")

        controller.turnOn()

        assertTrue(shell.executedMatching("disable-user --user 0 com\\.sec\\.imsservice").isEmpty())
        assertEquals(1, shell.executedMatching("disable-user --user 0 com\\.shannon\\.imsservice").size)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_SAMSUNG_IMS_KEPT })
    }

    @Test
    fun reapply_reEnablesSamsungImsDisabledByAnOlderVersion() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        controller.turnOn()
        markImsDisabledByAnOlderVersion()
        shell.executed.clear()

        controller.reapply()

        assertTrue(shell.executed.contains("pm enable ${BuiltInPresets.SAMSUNG_IMS_PACKAGE}"))
        assertEquals(emptyList<String>(), state.appliedSnapshot.value?.disabledPackages)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_SAMSUNG_IMS_REENABLED })
    }

    @Test
    fun repairSamsungIms_reEnablesWhatAnOlderVersionDisabled_withoutTurningOff() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        controller.turnOn()
        markImsDisabledByAnOlderVersion()
        shell.executed.clear()

        controller.repairSamsungIms()

        assertEquals(listOf("pm enable ${BuiltInPresets.SAMSUNG_IMS_PACKAGE}"), shell.executed)
        assertTrue(state.isOn.value)
        assertEquals(emptyList<String>(), state.appliedSnapshot.value?.disabledPackages)
        assertTrue(state.logEntries.value.any { it.stdout == GhostModeController.NOTE_SAMSUNG_IMS_REENABLED })
    }

    @Test
    fun repairSamsungIms_withNothingToRepair_runsNothing() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        controller.turnOn()
        shell.executed.clear()

        controller.repairSamsungIms()
        controller.turnOff()
        shell.executed.clear()
        controller.repairSamsungIms()

        assertTrue(shell.executed.isEmpty())
    }

    @Test
    fun repairSamsungIms_whenEnableFails_keepsItForTurningOff() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        controller.turnOn()
        markImsDisabledByAnOlderVersion()
        shell.on("pm enable", exitCode = 1)

        controller.repairSamsungIms()

        assertEquals(listOf(BuiltInPresets.SAMSUNG_IMS_PACKAGE), state.appliedSnapshot.value?.disabledPackages)
    }

    @Test
    fun reapply_customPresetNamingSamsungIms_isNotReEnabled() = runTest {
        val samsung = checkNotNull(presets.getPreset(BuiltInPresets.ID_SAMSUNG_ONE_UI))
        val custom = presets.saveCustomPreset(
            samsung.copy(
                isBuiltIn = false,
                onCommands = samsung.onCommands + "pm disable-user --user 0 ${BuiltInPresets.SAMSUNG_IMS_PACKAGE} || true"
            )
        )
        state.setActivePresetId(custom.id)
        shell.on("pm disable-user", stdout = "new state: disabled-user")
        controller.turnOn()
        shell.executed.clear()

        controller.reapply()

        assertTrue(shell.executedMatching("pm enable").isEmpty())
        assertEquals(listOf(BuiltInPresets.SAMSUNG_IMS_PACKAGE), state.appliedSnapshot.value?.disabledPackages)
    }

    @Test
    fun packagesDisabledBeforehand_areNotReEnabled() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_ONEPLUS)
        shell.on("pm list packages -d", stdout = "package:${BuiltInPresets.QUALCOMM_IMS_PACKAGE}\n")
        shell.on("pm disable-user", stdout = "new state: disabled-user")
        shell.on("pm disable-user --user 0 ${BuiltInPresets.MEDIATEK_IMS_PACKAGE.replace(".", "\\.")}", stdout = "Unknown package")
        controller.turnOn()
        shell.executed.clear()

        controller.turnOff()

        assertTrue(shell.executedMatching("^pm enable").isEmpty())
    }

    @Test
    fun maskCapture_isFreshEachSession_butNeverTrustsLteOnly() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_STOCK_PIXEL)
        controller.turnOn()
        controller.turnOff()

        // Next session: the modem is still (or again) LTE-only — keep the known good mask.
        val fresh = FakeShell().apply { on("get-allowed-network-types", stdout = NetworkMask.LTE_ONLY) }
        val second = GhostModeController(fresh, presets, state, bootCount = { bootCount })
        second.turnOn()

        assertEquals(ORIGINAL_MASK, state.getSavedNetworkMask(0))
    }

    @Test
    fun maskCapture_acceptsNetworkTypeNames() = runTest {
        val namesShell = FakeShell().apply { on("get-allowed-network-types", stdout = "GSM|UMTS|LTE|NR") }
        GhostModeController(namesShell, presets, state).turnOn()

        assertEquals(NetworkMask.fromTypes(setOf(16, 3, 13, 20)), state.getSavedNetworkMask(0))
    }

    @Test
    fun needsReapply_afterBootCountChanges() = runTest {
        controller.turnOn()
        assertFalse(controller.needsReapply())

        bootCount = 8
        assertTrue(controller.needsReapply())

        controller.reapply()
        assertFalse(controller.needsReapply())
        assertTrue(state.isOn.value)
    }

    @Test
    fun reapply_keepsOriginalSettingsInsteadOfRecapturing() = runTest {
        state.setActivePresetId(BuiltInPresets.ID_SAMSUNG_ONE_UI)
        shell.on("settings get global preferred_network_mode", stdout = "33")
        controller.turnOn()

        bootCount = 8
        // After the first ON the key reads as LTE-only; re-applying must not overwrite the original.
        val afterBoot = FakeShell().apply { on("settings get", stdout = "11") }
        GhostModeController(afterBoot, presets, state, bootCount = { bootCount }).reapply()

        assertEquals("33", state.appliedSnapshot.value?.settingsOriginals?.get("global/preferred_network_mode"))
        assertTrue(afterBoot.executedMatching("settings get global").isEmpty())
    }

    @Test
    fun legacyOnState_withoutSnapshot_restoresPresetPackages() = runTest {
        // State written by 0.1.x: ON flag without snapshot.
        store.edit { putBoolean("is_on", true) }
        store.edit { putString("active_preset_id", BuiltInPresets.ID_SAMSUNG_ONE_UI) }
        val legacyState = GhostStateRepository(store)
        val legacyController = GhostModeController(shell, presets, legacyState)

        legacyController.turnOff()

        assertTrue(shell.executed.contains("pm enable ${BuiltInPresets.SAMSUNG_IMS_PACKAGE}"))
        assertTrue(shell.executed.contains("pm enable ${BuiltInPresets.SAMSUNG_IMS_PACKAGE_NEW}"))
        assertFalse(legacyState.isOn.value)
    }

    @Test
    fun selectPreset_isRejectedWhileOn() = runTest {
        controller.turnOn()

        assertFalse(controller.selectPreset(BuiltInPresets.ID_STOCK_PIXEL))
        assertEquals(BuiltInPresets.DEFAULT_ID, state.activePresetId.value)
    }

    @Test
    fun concurrentCall_isRejectedAsBusy() = runTest {
        shell.gate = CompletableDeferred()
        val first = async { controller.turnOn() }
        yield()

        assertTrue(controller.isBusy.value)
        assertEquals(TurnOutcome.Failure(FailureReason.BUSY), controller.turnOff())

        shell.gate!!.complete(Unit)
        assertTrue(first.await() is TurnOutcome.Success)
    }

    @Test
    fun diagnostics_reportBlockedWhenLteOnlyAndNoIms() = runTest {
        shell.on("get-allowed-network-types", stdout = NetworkMask.LTE_ONLY)
        shell.on("pm list packages -d", stdout = "package:org.codeaurora.ims\npackage:com.other\n")

        val report = controller.runDiagnostics()
        assertNotNull(report)
        report!!

        assertTrue(report.callsLikelyBlocked)
        assertEquals(listOf("org.codeaurora.ims"), report.disabledImsPackages)
    }

    @Test
    fun diagnostics_duringTurnOn_waitsForItInsteadOfFailing() = runTest {
        // #21: the diagnostics screen now reads again right after a turn-on or turn-off.
        shell.gate = CompletableDeferred()
        val turnOn = async { controller.turnOn() }
        yield()
        val report = async { controller.runDiagnostics() }
        yield()
        assertFalse(report.isCompleted)

        shell.gate!!.complete(Unit)

        assertTrue(turnOn.await() is TurnOutcome.Success)
        assertNotNull(report.await())
    }

    @Test
    fun diagnostics_ignoresPackagesThatOnlyContainIms() = runTest {
        // #7: "acidburn.stims" is not an IMS package, and Shizuku may not enable it.
        shell.on(
            "pm list packages -d",
            stdout = "package:acidburn.stims\npackage:com.sec.imsservice\npackage:com.claims.app\n"
        )

        val report = controller.runDiagnostics()!!

        assertEquals(listOf("com.sec.imsservice"), report.disabledImsPackages)
    }

    private companion object {
        const val ORIGINAL_MASK = "11001111101111111111"
    }
}
