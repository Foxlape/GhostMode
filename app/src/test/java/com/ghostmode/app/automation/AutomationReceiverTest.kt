package com.ghostmode.app.automation

import com.ghostmode.app.automation.AutomationReceiver.Timer
import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationReceiverTest {

    private val now = 1_800_000_000_000L

    private fun timer(vararg extras: Pair<String, Any?>): Timer {
        val map = extras.toMap()
        return AutomationReceiver.timer(now) { map[it] }
    }

    private fun after(ms: Long) = Timer.Set(now + ms)

    @Test
    fun noTimer() {
        assertEquals(Timer.None, timer())
        assertEquals(Timer.None, timer("other" to 5))
    }

    @Test
    fun minutes_acceptsNumbersAndStrings() {
        assertEquals(after(60 * 60_000L), timer("minutes" to 60))
        assertEquals(after(90 * 60_000L), timer("minutes" to 90L))
        // Tasker sends every extra as a string.
        assertEquals(after(45 * 60_000L), timer("minutes" to " 45 "))
    }

    @Test
    fun minutes_acceptsFractions() {
        assertEquals(after(90_000L), timer("minutes" to 1.5))
        assertEquals(after(90_000L), timer("minutes" to 1.5f))
        assertEquals(after(30_000L), timer("minutes" to "0.5"))
    }

    @Test
    fun seconds() {
        assertEquals(after(90_000L), timer("seconds" to 90))
        assertEquals(after(1_500L), timer("seconds" to 1.5))
        assertEquals(after(30_000L), timer("seconds" to "30"))
    }

    @Test
    fun until_acceptsUnixSecondsAndMilliseconds() {
        val inAnHour = now + 3_600_000L
        assertEquals(Timer.Set(inAnHour), timer("until" to inAnHour / 1000))
        assertEquals(Timer.Set(inAnHour), timer("until" to (inAnHour / 1000).toInt()))
        assertEquals(Timer.Set(inAnHour), timer("until" to inAnHour))
        assertEquals(Timer.Set(inAnHour), timer("until" to (inAnHour / 1000).toString()))
    }

    @Test
    fun until_winsOverSeconds_whichWinOverMinutes() {
        val inAnHour = now + 3_600_000L
        assertEquals(Timer.Set(inAnHour), timer("minutes" to 5, "seconds" to 5, "until" to inAnHour))
        assertEquals(after(5_000L), timer("minutes" to 5, "seconds" to 5))
    }

    @Test
    fun wrongValue_isInvalid_withoutFallingBack() {
        assertEquals(Timer.Invalid("minutes"), timer("minutes" to "soon"))
        assertEquals(Timer.Invalid("minutes"), timer("minutes" to 0))
        assertEquals(Timer.Invalid("minutes"), timer("minutes" to -5))
        assertEquals(Timer.Invalid("minutes"), timer("minutes" to 8 * 24 * 60))
        assertEquals(Timer.Invalid("minutes"), timer("minutes" to Double.NaN))
        assertEquals(Timer.Invalid("seconds"), timer("seconds" to 0.4))
        assertEquals(Timer.Invalid("seconds"), timer("seconds" to "1e400"))
        assertEquals(Timer.Invalid("until"), timer("until" to (now - 60_000L) / 1000))
        assertEquals(Timer.Invalid("until"), timer("until" to now + 8 * 24 * 3_600_000L))
        assertEquals(Timer.Invalid("until"), timer("until" to Long.MIN_VALUE))
        // A broken `until` must not quietly turn into the `minutes` timer.
        assertEquals(Timer.Invalid("until"), timer("until" to "tomorrow", "minutes" to 60))
    }

    @Test
    fun aWeekIsTheLongestTimer() {
        assertEquals(after(7 * 24 * 3_600_000L), timer("minutes" to 7 * 24 * 60))
    }
}
