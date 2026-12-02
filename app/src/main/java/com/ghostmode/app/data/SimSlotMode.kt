package com.ghostmode.app.data

enum class SimSlotMode(val slots: List<Int>) {
    ALL(listOf(0, 1)),
    SIM_1(listOf(0)),
    SIM_2(listOf(1));

    /**
     * This mode, unless it picks a slot without a SIM, which has nothing to block: then the SIM that is
     * there, or [ALL] if neither can be told. [carriers] has one entry per slot, `null` for an empty one.
     */
    fun withoutEmptySlot(carriers: List<String?>): SimSlotMode {
        if (carriers.isEmpty() || this == ALL || carriers.getOrNull(slots.single()) != null) return this
        return entries.firstOrNull { it != ALL && carriers.getOrNull(it.slots.single()) != null } ?: ALL
    }

    companion object {
        fun fromStorage(value: String?): SimSlotMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ALL
    }
}
