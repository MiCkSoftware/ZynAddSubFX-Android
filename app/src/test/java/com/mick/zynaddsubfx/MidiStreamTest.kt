package com.mick.zynaddsubfx

import org.junit.Assert.assertEquals
import org.junit.Test

class MidiStreamTest {
    private val messages = mutableListOf<Triple<Int, Int, Int>>()
    private val stream = MidiStream { status, first, second -> messages.add(Triple(status, first, second)) }

    @Test
    fun runningStatusSurvivesSplitPacketsAndInterleavedRealtimeBytes() {
        stream.receive(byteArrayOf(0x92.toByte(), 60))
        stream.receive(byteArrayOf(0xf8.toByte(), 100, 61, 0, 0x82.toByte(), 60, 0))

        assertEquals(
            listOf(Triple(0x92, 60, 100), Triple(0x92, 61, 0), Triple(0x82, 60, 0)),
            messages,
        )
    }

    @Test
    fun sysexSystemCommonAndFlushCancelRunningStatus() {
        stream.receive(byteArrayOf(0x90.toByte(), 60, 0xf0.toByte(), 1, 2, 0xf7.toByte(), 60, 99))
        stream.receive(byteArrayOf(0xb1.toByte(), 64, 127, 0xf2.toByte(), 0, 1, 64, 0))
        stream.receive(byteArrayOf(0xe4.toByte(), 0))
        stream.reset()
        stream.receive(byteArrayOf(64, 0xc3.toByte(), 7, 8, 0xd3.toByte(), 10))

        assertEquals(
            listOf(Triple(0xb1, 64, 127), Triple(0xc3, 7, 0), Triple(0xc3, 8, 0), Triple(0xd3, 10, 0)),
            messages,
        )
    }
}
