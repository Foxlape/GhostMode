package com.ghostmode.app.system

import android.util.Log
import java.io.IOException

/**
 * Names of the carriers of the inserted SIMs, so the SIM choice can say "Vodafone" instead of "SIM 2".
 *
 * Read from the `gsm.sim.operator.alpha` system property, which lists the carrier of every slot separated by
 * commas, with nothing for an empty slot (`,Vodafone`). Unlike the SubscriptionManager API it needs no permission.
 */
object SimCarriers {

    private const val TAG = "GhostSimCarriers"
    private const val PROPERTY = "gsm.sim.operator.alpha"

    /** Blocks while `getprop` runs, so call it off the main thread. Empty if the property can't be read. */
    fun read(): List<String?> = parse(
        try {
            ProcessBuilder("getprop", PROPERTY).redirectErrorStream(true).start()
                .inputStream.bufferedReader().use { it.readText() }
        } catch (error: IOException) {
            Log.w(TAG, "Could not read $PROPERTY", error)
            null
        }
    )

    /**
     * A slot is empty once the carriers were read and this one has no name. Until then, or if they can't be
     * read, it is unknown, which is not the same.
     */
    fun isSlotEmpty(slot: Int, carriers: List<String?>): Boolean = carriers.isNotEmpty() && carriers.getOrNull(slot) == null

    /** One entry per slot, in slot order; `null` where the slot is empty or has no name. */
    fun parse(value: String?): List<String?> {
        if (value.isNullOrBlank()) return emptyList()
        return value.trim().split(",").map { it.trim().ifEmpty { null } }
    }
}
