package com.kestriel.library

import com.kestriel.data.db.MediaDao
import com.kestriel.data.db.MediaEntity
import com.kestriel.data.db.PlaylistDao
import com.kestriel.data.db.PlaylistEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class LibraryRepository(
    private val mediaDao: MediaDao,
    private val playlistDao: PlaylistDao,
) {
    fun observeMedia(): Flow<List<MediaEntity>> = mediaDao.observeAll()
    fun observePlaylists(): Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()

    suspend fun upsertMedia(entity: MediaEntity) = mediaDao.upsert(entity)

    suspend fun removeMedia(id: String) = mediaDao.delete(id)

    suspend fun setFavorite(id: String, favorite: Boolean) {
        val row = mediaDao.get(id) ?: return
        mediaDao.update(row.copy(favorite = favorite))
    }

    suspend fun rememberPosition(id: String, positionMs: Long, durationMs: Long, playedAt: Long) {
        val row = mediaDao.get(id) ?: return
        mediaDao.update(
            row.copy(
                positionMs = positionMs,
                durationMs = if (durationMs > 0) durationMs else row.durationMs,
                lastPlayedAt = playedAt,
            ),
        )
    }

    suspend fun createPlaylist(name: String): String {
        val id = UUID.randomUUID().toString()
        playlistDao.upsertPlaylist(
            PlaylistEntity(id = id, name = name.trim(), createdAt = System.currentTimeMillis()),
        )
        return id
    }
}
