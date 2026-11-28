package com.ghostmode.app.scheduling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ghostmode.app.data.ScheduleEntry
import java.util.Calendar

class ScheduleWindowTest {

    @Test
    fun overnightWindow() {
        val start = 23 * 60
        val end = 8 * 60
        assertTrue(ScheduleWindow.contains(0, start, end))
        assertTrue(ScheduleWindow.contains(23 * 60 + 30, start, end))
        assertTrue(ScheduleWindow.contains(7 * 60 + 59, start, end))
        assertFalse(ScheduleWindow.contains(8 * 60, start, end))
        assertFalse(ScheduleWindow.contains(14 * 60, start, end))
    }

    @Test
    fun daytimeWindow() {
        assertTrue(ScheduleWindow.contains(12 * 60, 9 * 60, 18 * 60))
        assertFalse(ScheduleWindow.contains(8 * 60, 9 * 60, 18 * 60))
        assertFalse(ScheduleWindow.contains(18 * 60, 9 * 60, 18 * 60))
    }

    @Test
    fun emptyWindow_neverContains() {
        assertFalse(ScheduleWindow.contains(600, 600, 600))
    }

    @Test
    fun durationWrapsOverMidnight() {
        assertEquals(9 * 60, ScheduleWindow.durationMinutes(23 * 60, 8 * 60))
        assertEquals(9 * 60, ScheduleWindow.durationMinutes(9 * 60, 18 * 60))
    }

    @Test
    fun nextOccurrence_isStrictlyInTheFuture() {
        val now = System.currentTimeMillis()
        val next = ScheduleWindow.nextOccurrenceMs(now, ScheduleWindow.currentMinuteOfDay(now))
        assertTrue(next > now)
        assertTrue(next - now <= 24 * 3_600_000L)
    }

    // 2026-11-16 is a Monday.
    private fun at(day: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private val friday = 20
    private val saturday = 21
    private val sunday = 22
    private val monday = 23

    @Test
    fun weekdayWindow_skipsTheWeekend() {
        val days = ScheduleWindow.WEEKDAYS
        assertTrue(ScheduleWindow.isActive(at(friday, 12), 8 * 60, 20 * 60, days))
        assertFalse(ScheduleWindow.isActive(at(saturday, 12), 8 * 60, 20 * 60, days))
        assertFalse(ScheduleWindow.isActive(at(friday, 20), 8 * 60, 20 * 60, days))
    }

    @Test
    fun overnightWindow_belongsToTheDayItStarts() {
        val days = ScheduleWindow.dayBit(Calendar.FRIDAY)
        assertTrue(ScheduleWindow.isActive(at(friday, 23, 30), 23 * 60, 8 * 60, days))
        assertTrue(ScheduleWindow.isActive(at(saturday, 7), 23 * 60, 8 * 60, days))
        assertFalse(ScheduleWindow.isActive(at(saturday, 23, 30), 23 * 60, 8 * 60, days))
        assertFalse(ScheduleWindow.isActive(at(friday, 7), 23 * 60, 8 * 60, days))
    }

    @Test
    fun allDays_matchesTheDailyWindow() {
        for (hour in 0 until 24) {
            val now = at(saturday, hour, 15)
            assertEquals(
                ScheduleWindow.contains(hour * 60 + 15, 23 * 60, 8 * 60),
                ScheduleWindow.isActive(now, 23 * 60, 8 * 60, ScheduleWindow.ALL_DAYS)
            )
        }
    }

    @Test
    fun nextBoundary_jumpsOverTheWeekend() {
        val days = ScheduleWindow.WEEKDAYS
        assertEquals(at(friday, 20), ScheduleWindow.nextBoundaryMs(at(friday, 12), 8 * 60, 20 * 60, days))
        assertEquals(at(monday, 8), ScheduleWindow.nextBoundaryMs(at(friday, 21), 8 * 60, 20 * 60, days))
        assertEquals(at(monday, 8), ScheduleWindow.nextBoundaryMs(at(sunday, 12), 8 * 60, 20 * 60, days))
    }

    @Test
    fun nextBoundary_findsYesterdaysOvernightEnd() {
        val days = ScheduleWindow.dayBit(Calendar.FRIDAY)
        assertEquals(at(saturday, 8), ScheduleWindow.nextBoundaryMs(at(saturday, 2), 23 * 60, 8 * 60, days))
        assertEquals(at(friday + 7, 23), ScheduleWindow.nextBoundaryMs(at(saturday, 9), 23 * 60, 8 * 60, days))
    }

    @Test
    fun noDays_neverActive() {
        assertFalse(ScheduleWindow.isActive(at(friday, 12), 8 * 60, 20 * 60, 0))
        assertEquals(null, ScheduleWindow.nextBoundaryMs(at(friday, 12), 8 * 60, 20 * 60, 0))
    }

    // #14: workdays with a lunch break, and a later window overlapping the morning one.
    private val morning = ScheduleEntry(1, 8 * 60, 12 * 60, ScheduleWindow.WEEKDAYS)
    private val afternoon = ScheduleEntry(2, 13 * 60, 20 * 60, ScheduleWindow.WEEKDAYS)
    private val lateMorning = ScheduleEntry(3, 10 * 60, 14 * 60, ScheduleWindow.WEEKDAYS)

    @Test
    fun severalWindows_activeWhileAnyIs() {
        val windows = listOf(morning, afternoon)
        assertTrue(ScheduleWindow.isActive(at(friday, 9), windows))
        assertFalse(ScheduleWindow.isActive(at(friday, 12, 30), windows))
        assertTrue(ScheduleWindow.isActive(at(friday, 15), windows))
        assertFalse(ScheduleWindow.isActive(at(saturday, 9), windows))
        assertFalse(ScheduleWindow.isActive(at(friday, 9), listOf(morning.copy(enabled = false), afternoon)))
    }

    @Test
    fun severalWindows_nextBoundaryIsTheNearest() {
        val windows = listOf(afternoon, morning)
        assertEquals(at(friday, 12), ScheduleWindow.nextBoundaryMs(at(friday, 9), windows))
        assertEquals(at(friday, 13), ScheduleWindow.nextBoundaryMs(at(friday, 12, 30), windows))
        assertEquals(at(monday, 8), ScheduleWindow.nextBoundaryMs(at(friday, 21), windows))
        assertEquals(null, ScheduleWindow.nextBoundaryMs(at(friday, 9), listOf(morning.copy(enabled = false))))
    }

    @Test
    fun boundary_lunchBreakTurnsOffAndBackOn() {
        val windows = listOf(morning, afternoon)
        assertEquals(ScheduleWindow.BoundaryAction.TURN_ON, ScheduleWindow.boundaryAction(at(friday, 8), windows, isOn = false))
        assertEquals(ScheduleWindow.BoundaryAction.TURN_OFF, ScheduleWindow.boundaryAction(at(friday, 12), windows, isOn = true))
        assertEquals(ScheduleWindow.BoundaryAction.TURN_ON, ScheduleWindow.boundaryAction(at(friday, 13), windows, isOn = false))
        assertEquals(ScheduleWindow.BoundaryAction.TURN_OFF, ScheduleWindow.boundaryAction(at(friday, 20), windows, isOn = true))
    }

    @Test
    fun boundary_overlappingWindowKeepsTheModeOn() {
        val windows = listOf(morning, lateMorning)
        // 10:00 starts the second window while the first is running: nothing to do.
        assertEquals(ScheduleWindow.BoundaryAction.NONE, ScheduleWindow.boundaryAction(at(friday, 10), windows, isOn = true))
        // 12:00 ends the first one, but 10:00 – 14:00 is still active.
        assertEquals(ScheduleWindow.BoundaryAction.NONE, ScheduleWindow.boundaryAction(at(friday, 12), windows, isOn = true))
        assertEquals(ScheduleWindow.BoundaryAction.TURN_OFF, ScheduleWindow.boundaryAction(at(friday, 14), windows, isOn = true))
    }

    @Test
    fun boundary_endOfOneWindowDoesNotUndoAManualChange() {
        // Turned off by hand at 11:00; the end of the first window at 12:00 must not turn it back on.
        val windows = listOf(morning, lateMorning)
        assertEquals(ScheduleWindow.BoundaryAction.NONE, ScheduleWindow.boundaryAction(at(friday, 12), windows, isOn = false))
    }

    @Test
    fun boundary_backToBackWindowsStayOn() {
        val windows = listOf(morning, ScheduleEntry(4, 12 * 60, 18 * 60, ScheduleWindow.WEEKDAYS))
        assertEquals(ScheduleWindow.BoundaryAction.NONE, ScheduleWindow.boundaryAction(at(friday, 12), windows, isOn = true))
    }

    @Test
    fun boundary_overnightWindowEndsOnTheNextDay() {
        val night = listOf(ScheduleEntry(5, 23 * 60, 8 * 60, dayBitOf(Calendar.FRIDAY)))
        assertEquals(ScheduleWindow.BoundaryAction.TURN_ON, ScheduleWindow.boundaryAction(at(friday, 23), night, isOn = false))
        assertEquals(ScheduleWindow.BoundaryAction.TURN_OFF, ScheduleWindow.boundaryAction(at(saturday, 8), night, isOn = true))
    }

    private fun dayBitOf(calendarDay: Int) = ScheduleWindow.dayBit(calendarDay)

    @Test
    fun weekOrder_followsTheLocale() {
        assertEquals(Calendar.MONDAY, ScheduleWindow.week(Calendar.MONDAY).first())
        assertEquals(Calendar.SUNDAY, ScheduleWindow.week(Calendar.MONDAY).last())
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), ScheduleWindow.week(Calendar.SUNDAY))
        assertEquals(ScheduleWindow.WEEKDAYS or ScheduleWindow.WEEKEND, ScheduleWindow.ALL_DAYS)
        assertEquals(1, ScheduleWindow.dayBit(Calendar.MONDAY))
        assertEquals(64, ScheduleWindow.dayBit(Calendar.SUNDAY))
    }
}
