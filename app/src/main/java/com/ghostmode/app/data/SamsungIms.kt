package com.ghostmode.app.data

/** Whether Ghost Mode may unbind Samsung's IMS service when the carrier forces VoLTE back on (#7). */
enum class ImsUnbindPolicy {
    /** Unbind it from telephony instead of asking for a restart. */
    ALLOWED,

    /** The phone restarted while it was unbound: nothing is unbound until the user says who restarted it. */
    ASK,

    /** The user said the phone restarted by itself while unbound; "Try again" on the home screen takes it back. */
    BLOCKED,

    /** It restarted by itself again after "Try again" (#7): never unbind on this phone and stop offering to retry. */
    BLOCKED_FOR_GOOD;

    companion object {
        fun fromStorage(value: String?): ImsUnbindPolicy? = entries.firstOrNull { it.name == value }
    }
}

/** What the home screen suggests after turning on on Samsung; only valid until the phone restarts. */
enum class RestartHint {
    NONE,

    /** The IMS service keeps running until a restart, so calls may come through. */
    NEEDED,

    /** The IMS service was unbound instead of restarting; the user should check with a call. */
    CHECK_CALLS;

    companion object {
        fun fromStorage(value: String?): RestartHint = entries.firstOrNull { it.name == value } ?: NONE
    }
}

data class RestartAdvice(val hint: RestartHint, val bootCount: Int) {
    companion object {
        val NONE = RestartAdvice(RestartHint.NONE, AppliedSnapshot.BOOT_COUNT_UNKNOWN)
    }
}
