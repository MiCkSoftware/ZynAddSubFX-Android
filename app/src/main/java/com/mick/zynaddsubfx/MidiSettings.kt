package com.mick.zynaddsubfx

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun MidiSettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
    }
}

@Composable
internal fun MidiSettingsDialog(
    midi: MidiInput,
    selectedSource: String?,
    onSelectSource: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("MIDI input") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                if (!midi.supported) {
                    Text("This device does not support Android MIDI.")
                } else {
                    DropdownMenuItem(
                        text = { Text("Off") },
                        leadingIcon = {
                            RadioButton(midi.sources.none { it.key == selectedSource }, onClick = null)
                        },
                        onClick = { onSelectSource(null) },
                    )
                    if (midi.sources.isEmpty()) Text("Connect a MIDI 1.0 controller to Android.")
                    midi.sources.forEach { source ->
                        DropdownMenuItem(
                            text = { Text(source.label) },
                            leadingIcon = {
                                RadioButton(selectedSource == source.key, onClick = null)
                            },
                            trailingIcon = {
                                if (midi.connectedKey == source.key) Text("Connected")
                            },
                            onClick = { onSelectSource(source.key) },
                        )
                    }
                    midi.error?.let { Text(it) }
                }
            }
        },
    )
}
