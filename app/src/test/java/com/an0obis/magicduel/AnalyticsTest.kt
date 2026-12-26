package com.an0obis.magicduel

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsTest {
    private class Memory : Analytics.Marks {
        val values = HashMap<String, Long>()
        override fun get(key: String) = values[key] ?: 0L
        override fun set(key: String, value: Long) {
            values[key] = value
        }
    }

    private class Recorder : Analytics.Sink {
        val seen = ArrayList<String>()
        override fun enable(on: Boolean) {
            seen += if (on) "on" else "off"
        }
        override fun property(name: String, value: String) {
            seen += "$name=$value"
        }
        override fun event(name: String, params: Map<String, Long>) {
            seen += name + if (params.isEmpty()) "" else "$params"
        }
    }

    private val marks = Memory()
    private val sink = Recorder()
    private val analytics = Analytics(marks, sink)

    @Test
    fun nothingIsSentBeforeThePlayerMayBeMeasured() {
        analytics.property("half", "a")
        analytics.once("won")
        analytics.allow(null)
        assertEquals(emptyList<String>(), sink.seen)
        analytics.allow(true)
        analytics.event("play", mapOf("others" to 2L))
        assertEquals(listOf("on", "half=a", "won", "play{others=2}"), sink.seen)
    }

    @Test
    fun aRefusalDropsWhatWaitedAndEverythingAfter() {
        analytics.event("play")
        analytics.allow(false)
        analytics.event("play")
        analytics.property("half", "a")
        assertEquals(listOf("off"), sink.seen)
        // Changed in "Privacy choices" later: measured from then on.
        analytics.allow(true)
        analytics.event("again")
        assertEquals(listOf("off", "on", "half=a", "again"), sink.seen)
    }

    @Test
    fun theSameAnswerAgainChangesNothing() {
        analytics.allow(true)
        analytics.allow(true)
        analytics.allow(null)
        analytics.event("play")
        assertEquals(listOf("on", "play"), sink.seen)
    }

    @Test
    fun aMilestoneCountsOnce() {
        analytics.allow(true)
        analytics.once("won")
        analytics.once("won")
        // Also after a restart of the game.
        Analytics(marks, sink).apply { allow(true) }.once("won")
        analytics.passed("old")
        analytics.once("old")
        assertEquals(listOf("on", "won", "on"), sink.seen)
    }

    @Test
    fun aMilestoneCanCarryNumbers() {
        analytics.allow(true)
        analytics.once("left", mapOf("casts" to 3L))
        analytics.once("left", mapOf("casts" to 5L))
        assertEquals(listOf("on", "left{casts=3}"), sink.seen)
    }

    @Test
    fun onlyTheVeryNextDayIsANextDayReturn() {
        analytics.allow(true)
        analytics.opened(99) // a player from before this was measured
        analytics.firstDay(100)
        analytics.opened(100)
        assertEquals(listOf("on"), sink.seen)
        analytics.opened(101)
        analytics.opened(101)
        analytics.opened(102)
        assertEquals(listOf("on", Analytics.NEXT_DAY_RETURN), sink.seen)
    }

    @Test
    fun aLaterReturnIsNotANextDayReturn() {
        analytics.allow(true)
        analytics.firstDay(100)
        analytics.firstDay(101) // the first one stays
        analytics.opened(102)
        assertEquals(listOf("on"), sink.seen)
    }
}
