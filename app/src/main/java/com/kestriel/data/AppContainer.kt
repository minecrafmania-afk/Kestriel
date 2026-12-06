package com.kestriel.data

import android.content.Context
import com.kestriel.cobalt.CobaltClient
import com.kestriel.data.db.KestrielDatabase
import com.kestriel.data.settings.SettingsRepository
import com.kestriel.download.DownloadCoordinator
import com.kestriel.download.DownloadRepository
import com.kestriel.library.LibraryRepository
import com.kestriel.vault.VaultRepository
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

interface AppContainer {
    val database: KestrielDatabase
    val settings: SettingsRepository
    val library: LibraryRepository
    val vault: VaultRepository
    val downloads: DownloadRepository
    val cobalt: CobaltClient
    val http: OkHttpClient
    val coordinator: DownloadCoordinator
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    override val database: KestrielDatabase by lazy {
        KestrielDatabase.get(appContext)
    }

    override val settings: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    override val library: LibraryRepository by lazy {
        LibraryRepository(database.mediaDao(), database.playlistDao())
    }

    override val vault: VaultRepository by lazy {
        VaultRepository(appContext, database.vaultDao())
    }

    override val downloads: DownloadRepository by lazy {
        DownloadRepository(database.taskDao())
    }

    override val cobalt: CobaltClient by lazy {
        CobaltClient(http)
    }

    override val coordinator: DownloadCoordinator by lazy {
        DownloadCoordinator(
            context = appContext,
            http = http,
            downloads = downloads,
            library = library,
            vault = vault,
        )
    }
}
