package com.mick.zynaddsubfx

import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class MidiInputInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Suppress("DEPRECATION")
    fun virtualControllerPlaysWithoutPurchaseAndOffStopsReceiving() {
        val manager = checkNotNull(compose.activity.getSystemService(MidiManager::class.java))
        val devices = if (Build.VERSION.SDK_INT >= 33) {
            manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
        } else manager.devices.toSet()
        val info = devices.firstOrNull {
            it.properties.getString(MidiDeviceInfo.PROPERTY_NAME) == "Test MIDI Controller"
        }
        checkNotNull(info) { "Android did not register the test MIDI controller" }
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Test MIDI Controller").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Test MIDI Controller").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Connected").fetchSemanticsNodes().isNotEmpty()
        }
        val engine = SynthEngine(compose.activity)
        assertTrue(engine.loadPackagedPreset("presets/banks/Cormi_Noise/0013-Passa_asteroide.xiz", 0))
        assertTrue(engine.setPartEnabled(0, true))
        assertTrue(engine.setPartReceiveChannel(0, 0))
        engine.setMasterVolumeNormalized(0.6f)

        val opened = CompletableFuture<MidiDevice?>()
        manager.openDevice(info, { opened.complete(it) }, Handler(Looper.getMainLooper()))
        checkNotNull(opened.get(5, TimeUnit.SECONDS)).use { device ->
            checkNotNull(device.openInputPort(0)).use { port ->
                engine.clearRecentOutputPeak()
                val events = byteArrayOf(
                    0x90.toByte(), 60, 110,
                    0xb0.toByte(), 64, 127, 1, 103,
                    0xe0.toByte(), 0, 80,
                )
                port.send(events, 0, events.size)
                try {
                    compose.waitUntil(5_000) {
                        engine.recentOutputPeak() > 0f &&
                            engine.performanceSnapshot(0).let { it.sustain && it.modulation == 103 && it.pitch == 2048 }
                    }
                } catch (e: ComposeTimeoutException) {
                    throw AssertionError(
                        "MIDI note or controls missing: peak=${engine.recentOutputPeak()}, " +
                            "performance=${engine.performanceSnapshot(0)}, audio=${engine.isAudioRunning()}",
                        e,
                    )
                }
                compose.onNodeWithText("Off").performClick()
                compose.waitUntil(5_000) {
                    engine.performanceSnapshot(0).let { !it.sustain && it.pitch == 0 }
                }
                val sustain = byteArrayOf(0xb0.toByte(), 64, 127)
                port.send(sustain, 0, sustain.size)
                compose.waitForIdle()
                assertTrue(!engine.performanceSnapshot(0).sustain)
            }
        }
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithContentDescription("About").assertExists()
    }
}
