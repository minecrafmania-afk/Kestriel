package com.kestriel.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kestriel.KestrielApp

@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val media by app.container.library.observeMedia().collectAsState(initial = emptyList())
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Library", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (media.isEmpty()) "No items yet. Import or download into the library."
            else "${media.size} pieces",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(media, key = { it.id }) { item ->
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

@Composable
fun PlaylistsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val lists by app.container.library.observePlaylists().collectAsState(initial = emptyList())
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Playlists", style = MaterialTheme.typography.headlineMedium)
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
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Vault", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (app.container.vault.isUnlocked) "Unlocked" else "Locked — set password to seal media",
            color = MaterialTheme.colorScheme.secondary,
        )
        items.forEach { Text(it.name) }
    }
}

@Composable
fun BrowserScreen(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Browser", style = MaterialTheme.typography.headlineMedium)
        Text(
            "WebView tabs + probe/Cobalt grab flow land next. Paste a media URL into Downloads for now.",
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
fun DownloadsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as KestrielApp
    val tasks by app.container.downloads.observe().collectAsState(initial = emptyList())
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Downloads", style = MaterialTheme.typography.headlineMedium)
        if (tasks.isEmpty()) {
            Text("Queue empty.", color = MaterialTheme.colorScheme.secondary)
        } else {
            tasks.forEach {
                Text("${it.filename} · ${it.status}")
            }
        }
    }
}
