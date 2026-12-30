package com.an0obis.magicduel

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ReminderTest {
    private fun at(now: String) = Reminder.at(LocalDateTime.parse(now)).toString()

    @Test
    fun remindsTomorrowAtTheTimeYouPlayed() {
        assertEquals("2026-12-31T18:25", at("2026-12-30T18:25"))
        assertEquals("over the end of the year", "2027-01-01T12:00", at("2026-12-31T12:00"))
    }

    @Test
    fun neverAtNight() {
        assertEquals("2026-12-31T20:30", at("2026-12-30T23:50"))
        assertEquals("2026-12-31T10:00", at("2026-12-30T00:20"))
        assertEquals("2026-12-31T10:00", at("2026-12-30T07:15"))
    }
}
