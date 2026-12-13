package com.mick.zynaddsubfx

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Serialize MIDI and touch input on the main thread. The engine command queue has a single producer.
internal class MidiInput(
    private val context: Context,
    private val canPlay: () -> Boolean,
    private val isTouchNoteHeld: (channel: Int, note: Int) -> Boolean,
    private val noteOn: (channel: Int, note: Int, velocity: Int) -> Unit,
    private val noteOff: (channel: Int, note: Int) -> Unit,
    private val setControl: (channel: Int, control: PerformanceControl, value: Int) -> Boolean,
) {
    data class Source(val device: MidiDeviceInfo, val port: Int, val label: String) {
        val key = "${device.id}:$port"
    }

    private val manager = context.getSystemService(MidiManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var device: MidiDevice? = null
    private var port: MidiOutputPort? = null
    private var requestedKey: String? = null
    private var connectionId = 0
    private val heldNotes = Array(16) { linkedSetOf<Int>() }
    private val sustained = BooleanArray(16)
    private val bent = BooleanArray(16)

    val supported = manager != null && context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)
    var sources by mutableStateOf<List<Source>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var connectedKey by mutableStateOf<String?>(null)
        private set

    private val callback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) = refreshSources()
        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            if (requestedKey?.substringBefore(':') == device.id.toString()) connect(null)
            refreshSources()
        }
    }

    @Suppress("DEPRECATION")
    fun start() {
        if (!supported) return
        val midi = manager ?: return
        if (Build.VERSION.SDK_INT >= 33) {
            midi.registerDeviceCallback(MidiManager.TRANSPORT_MIDI_BYTE_STREAM, context.mainExecutor, callback)
        } else {
            midi.registerDeviceCallback(callback, handler)
        }
        refreshSources()
    }

    @Suppress("DEPRECATION")
    private fun refreshSources() {
        val midi = manager ?: return
        val devices = if (Build.VERSION.SDK_INT >= 33) {
            midi.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
        } else midi.devices.toSet()
        sources = devices.flatMap { info ->
            val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI device ${info.id}"
            info.ports.filter { it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT }.map { output ->
                val label = when {
                    !output.name.isNullOrBlank() -> "$name · ${output.name}"
                    info.outputPortCount > 1 -> "$name · Port ${output.portNumber + 1}"
                    else -> name
                }
                Source(info, output.portNumber, label)
            }
        }.sortedWith(compareBy(Source::label, Source::key))
    }

    fun connect(source: Source?) {
        if (requestedKey == source?.key) return
        val id = ++connectionId
        requestedKey = source?.key
        connectedKey = null
        error = null
        runCatching { port?.close() }
        runCatching { device?.close() }
        port = null
        device = null
        releaseNotes()
        if (source == null) return

        val midi = manager ?: return
        val opened = runCatching {
            midi.openDevice(source.device, { openedDevice ->
                if (id != connectionId) {
                    runCatching { openedDevice?.close() }
                } else {
                    val openedPort = runCatching { openedDevice?.openOutputPort(source.port) }.getOrNull()
                    if (openedPort == null) {
                        runCatching { openedDevice?.close() }
                        error = "Could not open this MIDI port. Select it again to retry."
                    } else {
                        device = openedDevice
                        port = openedPort
                        val stream = MidiStream(::onMessage)
                        openedPort.connect(object : MidiReceiver() {
                            override fun onSend(data: ByteArray, offset: Int, count: Int, timestamp: Long) {
                                val packet = data.copyOfRange(offset, offset + count)
                                handler.post { if (id == connectionId) stream.receive(packet) }
                            }

                            override fun onFlush() {
                                handler.post {
                                    if (id == connectionId) {
                                        stream.reset()
                                        releaseNotes()
                                    }
                                }
                            }
                        })
                        connectedKey = source.key
                    }
                }
            }, handler)
        }
        if (opened.isFailure) error = "Could not open this MIDI port. Select it again to retry."
    }

    fun selectAgain() {
        if (error != null) connect(null)
    }

    fun isNoteHeld(channel: Int, note: Int) = note in heldNotes[channel]

    fun releaseNotes() {
        for (channel in heldNotes.indices) {
            if (sustained[channel]) setControl(channel, PerformanceControl.SUSTAIN, 0)
            if (bent[channel]) setControl(channel, PerformanceControl.PITCH, 0)
            sustained[channel] = false
            bent[channel] = false
            releaseChannelNotes(channel)
        }
    }

    private fun releaseChannelNotes(channel: Int) {
        heldNotes[channel].forEach { note ->
            if (!isTouchNoteHeld(channel, note)) noteOff(channel, note)
        }
        heldNotes[channel].clear()
    }

    fun stop() {
        if (supported) manager?.unregisterDeviceCallback(callback)
        connect(null)
        sources = emptyList()
    }

    private fun onMessage(status: Int, first: Int, second: Int) {
        if (!canPlay()) return
        val channel = status and 0x0f
        when (status and 0xf0) {
            0x80, 0x90 -> {
                if (status and 0xf0 == 0x90 && second > 0) {
                    if (heldNotes[channel].add(first) && !isTouchNoteHeld(channel, first)) {
                        noteOn(channel, first, second)
                    }
                } else if (heldNotes[channel].remove(first) && !isTouchNoteHeld(channel, first)) {
                    noteOff(channel, first)
                }
            }
            0xb0 -> when (first) {
                1 -> setControl(channel, PerformanceControl.MODULATION, second)
                64 -> if (setControl(channel, PerformanceControl.SUSTAIN, second)) sustained[channel] = second >= 64
                123 -> releaseChannelNotes(channel)
            }
            0xe0 -> {
                val pitch = (second shl 7) + first - 8192
                if (setControl(channel, PerformanceControl.PITCH, pitch)) bent[channel] = pitch != 0
            }
        }
    }
}
