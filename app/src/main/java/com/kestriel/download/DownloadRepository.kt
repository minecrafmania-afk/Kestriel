package com.kestriel.download

import com.kestriel.data.db.TaskDao
import com.kestriel.data.db.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class DownloadRepository(private val taskDao: TaskDao) {
    fun observe(): Flow<List<TaskEntity>> = taskDao.observeAll()

    suspend fun enqueue(
        url: String,
        filename: String,
        destination: String,
        source: String = "direct",
        resolvedUrl: String? = null,
    ): TaskEntity? {
        val normalized = normalizeUrl(url)
        val active = taskDao.active().map {
            TaskSnapshot(
                id = it.id,
                url = it.url,
                filename = it.filename,
                status = TaskStatus.valueOf(it.status.uppercase()),
                bytesDone = it.bytesDone,
                bytesTotal = it.bytesTotal,
                error = it.error,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
            )
        }
        if (isOpenDuplicate(active, normalized)) return null
        val now = System.currentTimeMillis()
        val entity = TaskEntity(
            id = UUID.randomUUID().toString(),
            url = normalized,
            filename = filename.ifBlank { "download.bin" },
            status = TaskStatus.WAITING.name.lowercase(),
            destination = destination,
            source = source,
            bytesDone = 0,
            bytesTotal = null,
            error = null,
            createdAt = now,
            updatedAt = now,
            resolvedUrl = resolvedUrl,
            resumeSupported = null,
        )
        taskDao.upsert(entity)
        return entity
    }

    suspend fun upsert(entity: TaskEntity) = taskDao.upsert(entity)

    suspend fun get(id: String) = taskDao.get(id)

    suspend fun delete(id: String) = taskDao.delete(id)
}
