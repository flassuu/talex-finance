package io.github.flassuu.talex.ui.haptics

import org.junit.Assert.assertEquals
import org.junit.Test

class TalexHapticsTest {

    private class RecordingSink : HapticSink {
        val feels = mutableListOf<Feel>()
        var cascades = 0

        override fun perform(feel: Feel) {
            feels += feel
        }

        override fun cascade(count: Int) {
            cascades++
        }
    }

    @Test
    fun firstFeelIsAlwaysEmitted() {
        val sink = RecordingSink()
        val haptics = TalexHaptics(sink, clock = { 0L })
        haptics.perform(Feel.Tap)
        assertEquals(listOf(Feel.Tap), sink.feels)
    }

    @Test
    fun debounceSuppressesRapidFeels() {
        var now = 0L
        val sink = RecordingSink()
        val haptics = TalexHaptics(sink, clock = { now }, debounceMillis = 35L)

        haptics.perform(Feel.Tap)
        now = 10L
        haptics.perform(Feel.Press)
        now = 34L
        haptics.perform(Feel.Tick)
        now = 35L
        haptics.perform(Feel.Confirm)

        assertEquals(listOf(Feel.Tap, Feel.Confirm), sink.feels)
    }

    @Test
    fun disabledHapticsEmitNothing() {
        val sink = RecordingSink()
        val haptics = TalexHaptics(sink, clock = { 100L })
        haptics.enabled = false

        haptics.perform(Feel.Confirm)
        haptics.cascade(3)

        assertEquals(emptyList<Feel>(), sink.feels)
        assertEquals(0, sink.cascades)
    }

    @Test
    fun cascadeIgnoresNonPositiveCounts() {
        val sink = RecordingSink()
        val haptics = TalexHaptics(sink, clock = { 100L })

        haptics.cascade(0)
        haptics.cascade(-2)
        assertEquals(0, sink.cascades)

        haptics.cascade(4)
        assertEquals(1, sink.cascades)
    }
}
