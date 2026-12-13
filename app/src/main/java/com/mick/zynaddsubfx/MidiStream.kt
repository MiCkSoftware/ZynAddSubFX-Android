package com.mick.zynaddsubfx

internal class MidiStream(private val onMessage: (status: Int, first: Int, second: Int) -> Unit) {
    private var runningStatus = 0
    private var dataRemaining = 0
    private var first = 0

    fun reset() {
        runningStatus = 0
        dataRemaining = 0
    }

    fun receive(bytes: ByteArray) {
        for (byte in bytes) {
            val value = byte.toInt() and 0xff
            when {
                value >= 0xf8 -> continue // Real-time bytes can appear inside any message.
                value >= 0xf0 -> reset()
                value >= 0x80 -> {
                    runningStatus = value
                    dataRemaining = messageLength()
                }
                runningStatus != 0 -> {
                    if (dataRemaining == 2) first = value
                    if (--dataRemaining == 0) {
                        val length = messageLength()
                        if (length == 1) onMessage(runningStatus, value, 0)
                        else onMessage(runningStatus, first, value)
                        dataRemaining = length
                    }
                }
            }
        }
    }

    private fun messageLength() = when (runningStatus and 0xf0) {
        0xc0, 0xd0 -> 1
        else -> 2
    }
}
