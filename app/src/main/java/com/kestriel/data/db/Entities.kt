package com.kestriel.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val mime: String,
    val size: Long,
    val durationMs: Long,
    val uri: String,
    val addedAt: Long,
    val lastPlayedAt: Long,
    val positionMs: Long,
    val favorite: Boolean,
    val source: String,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

@Entity(tableName = "playlist_entries")
data class PlaylistEntryEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val playlistId: String,
    val mediaId: String,
    val position: Int,
)

@Entity(tableName = "vault_items")
data class VaultEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val mime: String,
    val size: Long,
    val durationMs: Long,
    val sealPath: String,
    val addedAt: Long,
    val lastPlayedAt: Long,
    val positionMs: Long,
    val favorite: Boolean,
)

@Entity(tableName = "download_tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val url: String,
    val filename: String,
    val status: String,
    val destination: String,
    val source: String,
    val bytesDone: Long,
    val bytesTotal: Long?,
    val error: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val resolvedUrl: String?,
    val resumeSupported: Boolean?,
)
