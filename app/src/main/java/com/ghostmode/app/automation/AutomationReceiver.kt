package com.ghostmode.app.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ghostmode.app.appGraph
import com.ghostmode.app.data.CommandLogEntry
import com.ghostmode.app.domain.GhostModeController

/**
 * Lets Tasker, Automate, MacroDroid or `adb` turn the mode on and off with a broadcast (#14).
 * Off by default: while it is off, every request is dropped and noted in the command log, so a
 * user wondering why their automation does nothing can see it there.
 *
 * Manifest receivers only get broadcasts aimed at the app, so senders must set the package:
 * `am broadcast -p com.ghostmode.app -a com.ghostmode.app.action.TURN_ON --ei minutes 60`.
 */
class AutomationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action?.takeIf { it in ACTIONS } ?: return
        val graph = context.appGraph
        val state = graph.state
        if (!state.automationEnabled.value) {
            Log.w(TAG, "Ignored $action: automation is off in Settings")
            state.appendLog(CommandLogEntry(System.currentTimeMillis(), action, NOTE_DISABLED, "", GhostModeController.EXIT_NOTE))
            return
        }
        // Bundle.get is deprecated, but only it returns an extra without knowing its type first.
        @Suppress("DEPRECATION")
        val minutes = timerMinutes(intent.extras?.get(EXTRA_MINUTES))
        state.appendLog(CommandLogEntry(System.currentTimeMillis(), action, NOTE_RECEIVED, "", GhostModeController.EXIT_NOTE))
        val pendingResult = goAsync()
        graph.actions.launch {
            try {
                when (action) {
                    ACTION_TURN_ON -> turnOn(minutes)
                    ACTION_TURN_OFF -> turnOff()
                    ACTION_TOGGLE -> if (state.isOn.value) turnOff() else turnOn(minutes)
                }
            } catch (error: Exception) {
                Log.e(TAG, "Handling $action failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "GhostAutomation"
        const val ACTION_TURN_ON = "com.ghostmode.app.action.TURN_ON"
        const val ACTION_TURN_OFF = "com.ghostmode.app.action.TURN_OFF"
        const val ACTION_TOGGLE = "com.ghostmode.app.action.TOGGLE"
        const val EXTRA_MINUTES = "minutes"
        private val ACTIONS = setOf(ACTION_TURN_ON, ACTION_TURN_OFF, ACTION_TOGGLE)

        const val NOTE_RECEIVED = "Request from an automation app."
        const val NOTE_DISABLED = "An automation app asked to change Ghost Mode, but automation is off in Settings."

        /** Accepts `minutes` sent as an int, a long or a string (Tasker sends strings); `null` means no timer. */
        fun timerMinutes(raw: Any?): Int? {
            val minutes = when (raw) {
                is Int -> raw
                is Long -> raw.toInt()
                is String -> raw.trim().toIntOrNull()
                else -> null
            }
            return minutes?.takeIf { it in 1..MAX_TIMER_MINUTES }
        }

        /** A week; longer timers are almost certainly a typo. */
        private const val MAX_TIMER_MINUTES = 7 * 24 * 60
    }
}
