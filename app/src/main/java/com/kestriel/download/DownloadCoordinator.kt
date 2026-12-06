package com.kestriel.download

import android.content.Context
import android.content.Intent
import com.kestriel.data.db.MediaEntity
import com.kestriel.data.db.TaskEntity
import com.kestriel.library.LibraryRepository
import com.kestriel.vault.VaultRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Orchestrates active downloads, concurrency limit, library/vault handoff.
 */
class DownloadCoordinator(
    private val context: Context,
    private val http: OkHttpClient,
    private val downloads: DownloadRepository,
    private val library: LibraryRepository,
    private val vault: VaultRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val paused = ConcurrentHashMap.newKeySet<String>()
    private val cancelled = ConcurrentHashMap.newKeySet<String>()
    private val gate = Mutex()

    fun startServiceIfNeeded() {
        val intent = Intent(context, DownloadForegroundService::class.java)
        context.startForegroundService(intent)
    }

    fun enqueueAndPump(
        url: String,
        filename: String,
        destination: String,
        source: String = "direct",
        resolvedUrl: String? = null,
    ) {
        scope.launch {
            downloads.enqueue(url, filename, destination, source, resolvedUrl)
            pump()
        }
    }

    fun pause(id: String) {
        paused.add(id)
    }

    fun resume(id: String) {
        paused.remove(id)
        cancelled.remove(id)
        scope.launch {
            val task = downloads.get(id) ?: return@launch
            if (task.status == TaskStatus.PAUSED.name.lowercase() ||
                task.status == TaskStatus.WAITING.name.lowercase()
            ) {
                downloads.upsert(
                    task.copy(
                        status = TaskStatus.WAITING.name.lowercase(),
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
            pump()
        }
    }

    fun cancel(id: String) {
        cancelled.add(id)
        paused.remove(id)
        jobs[id]?.cancel()
        scope.launch {
            val task = downloads.get(id) ?: return@launch
            downloads.upsert(
                task.copy(
                    status = TaskStatus.CANCELLED.name.lowercase(),
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun pump() {
        scope.launch {
            gate.withLock {
                val active = downloads.observe().first()
                    .filter {
                        it.status == TaskStatus.DOWNLOADING.name.lowercase() ||
                            it.status == TaskStatus.PROCESSING.name.lowercase()
                    }
                if (active.size >= ACTIVE_LIMIT) return@withLock

                val waiting = downloads.observe().first()
                    .filter { it.status == TaskStatus.WAITING.name.lowercase() }
                    .sortedBy { it.createdAt }

                val slots = ACTIVE_LIMIT - active.size
                waiting.take(slots).forEach { task ->
                    if (jobs.containsKey(task.id)) return@forEach
                    startServiceIfNeeded()
                    val job = scope.launch { execute(task) }
                    jobs[task.id] = job
                    job.invokeOnCompletion { jobs.remove(task.id) }
                }
            }
        }
    }

    private suspend fun execute(task: TaskEntity) {
        val partialDir = File(context.filesDir, "partials").also { it.mkdirs() }
        val partial = File(partialDir, task.id)
        val engine = DownloadEngine(http) { updated ->
            downloads.upsert(updated)
        }

        downloads.upsert(
            task.copy(
                status = TaskStatus.PROCESSING.name.lowercase(),
                updatedAt = System.currentTimeMillis(),
            ),
        )

        when (
            val result = engine.run(
                task = task,
                partialFile = partial,
                isCancelled = { cancelled.contains(task.id) },
                isPaused = { paused.contains(task.id) },
            )
        ) {
            is DownloadEngine.Result.Completed -> {
                finalizeDestination(result.task, result.file)
                cancelled.remove(task.id)
                paused.remove(task.id)
                pump()
            }
            is DownloadEngine.Result.Paused -> {
                downloads.upsert(result.task)
            }
            is DownloadEngine.Result.Cancelled -> {
                downloads.upsert(
                    task.copy(
                        status = TaskStatus.CANCELLED.name.lowercase(),
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
            is DownloadEngine.Result.Failed -> {
                downloads.upsert(
                    task.copy(
                        status = TaskStatus.FAILED.name.lowercase(),
                        error = result.message,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                pump()
            }
        }
    }

    private suspend fun finalizeDestination(task: TaskEntity, file: File) {
        when (task.destination) {
            "vault" -> {
                if (!vault.isUnlocked) {
                    downloads.upsert(
                        task.copy(
                            status = TaskStatus.FAILED.name.lowercase(),
                            error = "Vault locked — unlock then re-enqueue",
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                    return
                }
                val bytes = file.readBytes()
                vault.sealBytes(
                    name = task.filename,
                    mime = guessMime(task.filename),
                    kind = guessKind(task.filename),
                    plain = bytes,
                )
                file.delete()
            }
            else -> {
                val mediaDir = File(context.filesDir, "library").also { it.mkdirs() }
                val dest = File(mediaDir, task.filename.ifBlank { "${task.id}.bin" })
                if (dest.exists()) dest.delete()
                file.copyTo(dest, overwrite = true)
                file.delete()
                library.upsertMedia(
                    MediaEntity(
                        id = UUID.randomUUID().toString(),
                        name = dest.name,
                        kind = guessKind(dest.name),
                        mime = guessMime(dest.name),
                        size = dest.length(),
                        durationMs = 0,
                        uri = dest.toURI().toString(),
                        addedAt = System.currentTimeMillis(),
                        lastPlayedAt = 0,
                        positionMs = 0,
                        favorite = false,
                        source = task.source,
                    ),
                )
            }
        }
    }

    private fun guessMime(name: String): String = when {
        name.endsWith(".mp4", true) || name.endsWith(".m4v", true) -> "video/mp4"
        name.endsWith(".webm", true) -> "video/webm"
        name.endsWith(".mkv", true) -> "video/x-matroska"
        name.endsWith(".mp3", true) -> "audio/mpeg"
        name.endsWith(".m4a", true) -> "audio/mp4"
        name.endsWith(".wav", true) -> "audio/wav"
        name.endsWith(".ogg", true) -> "audio/ogg"
        else -> "application/octet-stream"
    }

    private fun guessKind(name: String): String {
        val mime = guessMime(name)
        return if (mime.startsWith("audio/")) "audio" else if (mime.startsWith("video/")) "video" else "other"
    }
}
