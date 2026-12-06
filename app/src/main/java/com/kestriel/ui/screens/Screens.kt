package com.kestriel.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.kestriel.KestrielApp
import com.kestriel.cobalt.CobaltResult
import com.kestriel.data.db.MediaEntity
import com.kestriel.player.PlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    playerController: PlayerController,
) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val media by app.container.library.observeMedia().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "imported"
            val size = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val kind = when {
                mime.startsWith("audio") -> "audio"
                mime.startsWith("video") -> "video"
                else -> "other"
            }
            app.container.library.upsertMedia(
                MediaEntity(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    kind = kind,
                    mime = mime,
                    size = size,
                    durationMs = 0,
                    uri = uri.toString(),
                    addedAt = System.currentTimeMillis(),
                    lastPlayedAt = 0,
                    positionMs = 0,
                    favorite = false,
                    source = "import",
                ),
            )
        }
    }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Library", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = { picker.launch(arrayOf("audio/*", "video/*", "*/*")) }) {
            Text("Import")
        }
        Text(
            if (media.isEmpty()) "No items yet. Import or download into the library."
            else "${media.size} pieces",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        PlayerChrome(playerController)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(media, key = { it.id }) { item ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            playerController.playUri(item.uri, item.name, item.positionMs)
                            scope.launch {
                                app.container.library.rememberPosition(
                                    item.id,
                                    item.positionMs,
                                    item.durationMs,
                                    System.currentTimeMillis(),
                                )
                            }
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${item.kind} · ${item.size} B",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerChrome(controller: PlayerController) {
    val state by controller.state.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = controller.player
                    useController = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            update = { it.player = controller.player },
        )
        if (state.title.isNotBlank()) {
            Text(state.title, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { controller.toggle() }) {
                    Text(if (state.playing) "Pause" else "Play")
                }
                TextButton(onClick = { controller.setRate(1f) }) { Text("1x") }
                TextButton(onClick = { controller.setRate(1.5f) }) { Text("1.5x") }
                TextButton(onClick = { controller.setRate(2f) }) { Text("2x") }
            }
        }
    }
}

@Composable
fun PlaylistsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val lists by app.container.library.observePlaylists().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Playlists", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("New playlist") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                if (name.isNotBlank()) {
                    scope.launch {
                        app.container.library.createPlaylist(name)
                        name = ""
                    }
                }
            },
        ) { Text("Create") }
        if (lists.isEmpty()) {
            Text("No playlists yet.", color = MaterialTheme.colorScheme.secondary)
        } else {
            lists.forEach { Text(it.name) }
        }
    }
}

@Composable
fun VaultScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val items by app.container.vault.items.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(app.container.vault.isUnlocked) }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Vault", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (unlocked) "Unlocked" else "Locked",
            color = MaterialTheme.colorScheme.secondary,
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                scope.launch {
                    runCatching {
                        app.container.vault.createVault(password.toCharArray())
                        unlocked = true
                        message = "Vault created and unlocked"
                        password = ""
                    }.onFailure { message = it.message ?: "Create failed" }
                }
            }) { Text("Create") }
            Button(onClick = {
                scope.launch {
                    runCatching {
                        app.container.vault.unlock(password.toCharArray())
                        unlocked = true
                        message = "Unlocked"
                        password = ""
                    }.onFailure { message = it.message ?: "Unlock failed" }
                }
            }) { Text("Unlock") }
            TextButton(onClick = {
                app.container.vault.lock()
                unlocked = false
                message = "Locked"
            }) { Text("Lock") }
        }
        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.secondary)
        }
        items.forEach { Text(it.name) }
    }
}

@Composable
fun BrowserScreen(modifier: Modifier = Modifier) {
    var url by remember { mutableStateOf("https://") }
    val context = LocalContext.current
    val app = context.applicationContext as KestrielApp
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }

    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Browser / Grab", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Media or page URL") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val name = url.substringAfterLast('/').ifBlank { "download.bin" }
                    .substringBefore('?')
                app.container.coordinator.enqueueAndPump(
                    url = url.trim(),
                    filename = name,
                    destination = "library",
                    source = "direct",
                )
                status = "Enqueued direct download"
            }) { Text("Download direct") }
            Button(onClick = {
                scope.launch {
                    val snap = app.container.settings.settings.first()
                    if (snap.cobaltUrl.isBlank()) {
                        status = "Cobalt URL empty — set via settings store or use direct"
                        return@launch
                    }
                    status = "Cobalt…"
                    val result = withContext(Dispatchers.IO) {
                        app.container.cobalt.request(snap.cobaltUrl, snap.cobaltKey, url.trim())
                    }
                    when (result) {
                        is CobaltResult.Tunnel -> {
                            app.container.coordinator.enqueueAndPump(
                                url = result.url,
                                filename = result.filename ?: "cobalt.bin",
                                destination = "library",
                                source = "cobalt",
                                resolvedUrl = result.url,
                            )
                            status = "Cobalt tunnel enqueued"
                        }
                        is CobaltResult.Redirect -> {
                            app.container.coordinator.enqueueAndPump(
                                url = result.url,
                                filename = result.filename ?: "cobalt.bin",
                                destination = "library",
                                source = "cobalt",
                                resolvedUrl = result.url,
                            )
                            status = "Cobalt redirect enqueued"
                        }
                        is CobaltResult.Picker -> {
                            val first = result.items.firstOrNull()
                            if (first == null) {
                                status = "Empty picker"
                            } else {
                                app.container.coordinator.enqueueAndPump(
                                    url = first.url,
                                    filename = "cobalt-pick.bin",
                                    destination = "library",
                                    source = "cobalt",
                                    resolvedUrl = first.url,
                                )
                                status = "Picker: took first of ${result.items.size}"
                            }
                        }
                        is CobaltResult.Error -> status = result.message
                    }
                }
            }) { Text("Cobalt") }
        }
        Text(
            "WebView tabs land next. Direct + Cobalt grab work from this bar.",
            color = MaterialTheme.colorScheme.secondary,
        )
        if (status.isNotBlank()) Text(status)
    }
}

@Composable
fun DownloadsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val tasks by app.container.downloads.observe().collectAsState(initial = emptyList())
    var url by remember { mutableStateOf("") }
    var filename by remember { mutableStateOf("") }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Downloads", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("URL") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = filename,
            onValueChange = { filename = it },
            label = { Text("Filename (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = {
            if (url.isBlank()) return@Button
            val name = filename.ifBlank {
                url.substringAfterLast('/').substringBefore('?').ifBlank { "download.bin" }
            }
            app.container.coordinator.enqueueAndPump(url.trim(), name, "library", "direct")
            url = ""
            filename = ""
        }) { Text("Enqueue") }
        if (tasks.isEmpty()) {
            Text("Queue empty.", color = MaterialTheme.colorScheme.secondary)
        } else {
            tasks.forEach { task ->
                Column(Modifier.padding(vertical = 4.dp)) {
                    Text("${task.filename} · ${task.status}")
                    Text(
                        "${task.bytesDone}" + (task.bytesTotal?.let { " / $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row {
                        TextButton(onClick = { app.container.coordinator.pause(task.id) }) {
                            Text("Pause")
                        }
                        TextButton(onClick = { app.container.coordinator.resume(task.id) }) {
                            Text("Resume")
                        }
                        TextButton(onClick = { app.container.coordinator.cancel(task.id) }) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}
