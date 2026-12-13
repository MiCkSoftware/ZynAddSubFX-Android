package com.mick.zynaddsubfx;

import android.media.midi.MidiDeviceService;
import android.media.midi.MidiReceiver;

import java.io.IOException;

// Android starts this service in the test APK's process, where only framework classes are needed.
public final class TestMidiEchoService extends MidiDeviceService {
    @Override
    public MidiReceiver[] onGetInputPortReceivers() {
        return new MidiReceiver[] {
            new MidiReceiver() {
                @Override
                public void onSend(byte[] data, int offset, int count, long timestamp) throws IOException {
                    getOutputPortReceivers()[0].send(data, offset, count, timestamp);
                }
            }
        };
    }
}
