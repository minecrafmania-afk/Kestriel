package com.kestriel.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.kestriel.player.PlayerController
import com.kestriel.ui.screens.BrowserScreen
import com.kestriel.ui.screens.SettingsScreen
import com.kestriel.ui.screens.DownloadsScreen
import com.kestriel.ui.screens.LibraryScreen
import com.kestriel.ui.screens.PlaylistsScreen
import com.kestriel.ui.screens.VaultScreen
import com.kestriel.ui.theme.KestrielTheme

class MainActivity : ComponentActivity() {
    private var playerController: PlayerController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val controller = PlayerController(this)
        playerController = controller
        setContent {
            KestrielTheme {
                var index by rememberSaveable { mutableIntStateOf(0) }
                val tabs = listOf(
                    Tab("Library", Icons.Default.LibraryMusic),
                    Tab("Playlists", Icons.Default.Folder),
                    Tab("Vault", Icons.Default.Lock),
                    Tab("Browser", Icons.Default.Language),
                    Tab("Downloads", Icons.Default.Download),
                    Tab("Settings", Icons.Default.Settings),
                )
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            tabs.forEachIndexed { i, tab ->
                                NavigationBarItem(
                                    selected = index == i,
                                    onClick = { index = i },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    },
                ) { padding ->
                    val mod = Modifier.padding(padding).fillMaxSize()
                    when (index) {
                        0 -> LibraryScreen(mod, controller)
                        1 -> PlaylistsScreen(mod)
                        2 -> VaultScreen(mod)
                        3 -> BrowserScreen(mod)
                        4 -> DownloadsScreen(mod)
                        else -> SettingsScreen(mod)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        playerController?.release()
        playerController = null
        super.onDestroy()
    }

    private data class Tab(val label: String, val icon: ImageVector)
}
