package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "local_songs")
data class LocalSong(
    @PrimaryKey val filePath: String,
    val title: String,
    val artist: String,
    val album: String,
    val movie: String,
    val singer: String,
    val musicDirector: String,
    val genre: String,
    val year: String,
    val language: String,
    val durationMs: Long,
    val fileSize: Long,
    val hash: String,
    val fingerprint: String,
    val lyrics: String,
    val albumArtworkUri: String? = null,
    val confidenceScore: Float = 1.0f,
    val isFavorite: Boolean = false,
    val addedDate: Long = System.currentTimeMillis(),
    val isDuplicate: Boolean = false,
    val duplicateOf: String? = null
) : Serializable

@Entity(tableName = "playlist_songs")
data class PlaylistSong(
    @PrimaryKey val id: String, // playlistUrl + "_" + index/title
    val playlistUrl: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val thumbnailUrl: String? = null
) : Serializable

@Entity(tableName = "ignored_songs")
data class IgnoredSong(
    @PrimaryKey val id: String // filePath or title
) : Serializable
