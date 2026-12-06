package com.kestriel.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kestriel.KestrielApp
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val settings by app.container.settings.settings.collectAsState(
        initial = com.kestriel.data.settings.AppSettings(),
    )
    val scope = rememberCoroutineScope()

    var cobaltUrl by remember(settings.cobaltUrl) { mutableStateOf(settings.cobaltUrl) }
    var cobaltKey by remember(settings.cobaltKey) { mutableStateOf(settings.cobaltKey) }
    var savedMsg by remember { mutableStateOf("") }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("dark", "light", "system").forEach { mode ->
                FilterChip(
                    selected = settings.theme == mode,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(theme = mode) }
                        }
                    },
                    label = { Text(mode) },
                )
            }
        }

        Text("Downloads", style = MaterialTheme.typography.titleMedium)
        Text("Default destination", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("library", "vault").forEach { dest ->
                FilterChip(
                    selected = settings.destination == dest,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(destination = dest) }
                        }
                    },
                    label = { Text(dest) },
                )
            }
        }

        Text("Cobalt", style = MaterialTheme.typography.titleMedium)
        Text(
            "Self-hosted instance base URL (no trailing path required). Optional API key.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        OutlinedTextField(
            value = cobaltUrl,
            onValueChange = { cobaltUrl = it },
            label = { Text("Cobalt URL") },
            placeholder = { Text("https://cobalt.example.com") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = cobaltKey,
            onValueChange = { cobaltKey = it },
            label = { Text("API key (optional)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                scope.launch {
                    app.container.settings.patch {
                        it.copy(
                            cobaltUrl = cobaltUrl.trim().trimEnd('/'),
                            cobaltKey = cobaltKey.trim(),
                        )
                    }
                    savedMsg = "Cobalt settings saved"
                }
            },
        ) { Text("Save Cobalt") }

        Text("Playback defaults", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1f, 1.25f, 1.5f, 2f).forEach { r ->
                FilterChip(
                    selected = settings.rate == r,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(rate = r) }
                        }
                    },
                    label = { Text("${r}x") },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("off", "one", "all").forEach { mode ->
                FilterChip(
                    selected = settings.repeat == mode,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(repeat = mode) }
                        }
                    },
                    label = { Text("repeat:$mode") },
                )
            }
        }
        FilterChip(
            selected = settings.shuffle,
            onClick = {
                scope.launch {
                    app.container.settings.patch { it.copy(shuffle = !it.shuffle) }
                }
            },
            label = { Text(if (settings.shuffle) "Shuffle on" else "Shuffle off") },
        )

        Text("Library defaults", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("name", "size", "added", "played").forEach { key ->
                FilterChip(
                    selected = settings.sortKey == key,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(sortKey = key) }
                        }
                    },
                    label = { Text(key) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("asc", "desc").forEach { dir ->
                FilterChip(
                    selected = settings.sortDir == dir,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(sortDir = dir) }
                        }
                    },
                    label = { Text(dir) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all", "video", "audio", "favorites").forEach { f ->
                FilterChip(
                    selected = settings.filter == f,
                    onClick = {
                        scope.launch {
                            app.container.settings.patch { it.copy(filter = f) }
                        }
                    },
                    label = { Text(f) },
                )
            }
        }

        if (savedMsg.isNotBlank()) {
            Text(savedMsg, color = MaterialTheme.colorScheme.primary)
        }

        Text(
            "Kestriel ${com.kestriel.BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}
