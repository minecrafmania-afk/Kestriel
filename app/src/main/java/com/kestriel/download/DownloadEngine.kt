package com.kestriel.download

import com.kestriel.data.db.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile

/**
 * HTTP download with Range pause/resume.
 * Uses [resumePlan] for 206 vs 200 handling.
 */
class DownloadEngine(
    private val http: OkHttpClient,
    private val onProgress: suspend (TaskEntity) -> Unit,
) {
    suspend fun run(
        task: TaskEntity,
        partialFile: File,
        isCancelled: () -> Boolean,
        isPaused: () -> Boolean,
    ): Result = withContext(Dispatchers.IO) {
        partialFile.parentFile?.mkdirs()
        var bytesDone = if (partialFile.exists()) partialFile.length() else 0L
        val url = task.resolvedUrl?.takeIf { it.isNotBlank() } ?: task.url

        val requestBuilder = Request.Builder().url(url).get()
        if (bytesDone > 0) {
            requestBuilder.header("Range", "bytes=$bytesDone-")
        }

        http.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful && response.code != 206) {
                return@withContext Result.Failed("HTTP ${response.code}")
            }

            val plan = resumePlan(bytesDone, response.code)
            if (plan == "restart") {
                bytesDone = 0
                if (partialFile.exists()) partialFile.delete()
            }

            val totalFromHeader = response.header("Content-Range")?.let { parseContentRangeTotal(it) }
                ?: response.header("Content-Length")?.toLongOrNull()?.let { len ->
                    if (response.code == 206) bytesDone + len else len
                }
                ?: task.bytesTotal

            val body = response.body ?: return@withContext Result.Failed("Empty body")
            val raf = RandomAccessFile(partialFile, "rw")
            raf.seek(bytesDone)

            val buffer = ByteArray(64 * 1024)
            var working = task.copy(
                status = TaskStatus.DOWNLOADING.name.lowercase(),
                bytesDone = bytesDone,
                bytesTotal = totalFromHeader,
                resumeSupported = response.code == 206 || bytesDone == 0L,
                updatedAt = System.currentTimeMillis(),
            )
            onProgress(working)

            body.byteStream().use { input ->
                while (true) {
                    if (isCancelled()) {
                        raf.close()
                        return@withContext Result.Cancelled
                    }
                    if (isPaused()) {
                        raf.close()
                        working = working.copy(
                            status = TaskStatus.PAUSED.name.lowercase(),
                            bytesDone = bytesDone,
                            updatedAt = System.currentTimeMillis(),
                        )
                        onProgress(working)
                        return@withContext Result.Paused(working)
                    }
                    val read = input.read(buffer)
                    if (read < 0) break
                    raf.write(buffer, 0, read)
                    bytesDone += read
                    working = working.copy(
                        bytesDone = bytesDone,
                        bytesTotal = totalFromHeader,
                        updatedAt = System.currentTimeMillis(),
                    )
                    onProgress(working)
                }
            }
            raf.close()

            val completed = working.copy(
                status = TaskStatus.COMPLETED.name.lowercase(),
                bytesDone = bytesDone,
                bytesTotal = totalFromHeader ?: bytesDone,
                updatedAt = System.currentTimeMillis(),
            )
            onProgress(completed)
            Result.Completed(completed, partialFile)
        }
    }

    private fun parseContentRangeTotal(header: String): Long? {
        val slash = header.lastIndexOf('/')
        if (slash < 0) return null
        val total = header.substring(slash + 1).trim()
        return total.toLongOrNull()
    }

    sealed class Result {
        data class Completed(val task: TaskEntity, val file: File) : Result()
        data class Paused(val task: TaskEntity) : Result()
        data object Cancelled : Result()
        data class Failed(val message: String) : Result()
    }
}
