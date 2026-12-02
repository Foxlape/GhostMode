package com.ghostmode.app.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ghostmode.app.appGraph

/**
 * Turns the mode on while the work profile is paused and off when it resumes (#23). Off by default:
 * until it is enabled in Settings every broadcast is ignored.
 *
 * The broadcast only says that the profile changed; the current state is read again instead, so a
 * late or repeated broadcast does no harm. The boot broadcast catches a profile that stayed paused
 * over a restart.
 */
class WorkProfileReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val graph = context.appGraph
        if (!graph.state.workProfileTriggerEnabled.value) return
        val pendingResult = goAsync()
        graph.actions.launch {
            try {
                syncWithWorkProfile()
            } catch (error: Exception) {
                Log.e(TAG, "Handling ${intent.action} failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "GhostWorkProfile"

        val ACTIONS = setOf(
            Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
            Intent.ACTION_BOOT_COMPLETED
        )
    }
}
