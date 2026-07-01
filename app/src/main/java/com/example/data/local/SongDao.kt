package com.example.data.local

import androidx.room.*
import com.example.data.model.LocalSong
import com.example.data.model.PlaylistSong
import com.example.data.model.IgnoredSong
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM local_songs ORDER BY title ASC")
    fun getAllSongs(): Flow<List<LocalSong>>

    @Query("SELECT * FROM local_songs WHERE isFavorite = 1 ORDER BY title ASC")
    fun getFavoriteSongs(): Flow<List<LocalSong>>

    @Query("SELECT * FROM local_songs WHERE isDuplicate = 1")
    fun getDuplicateSongs(): Flow<List<LocalSong>>

    @Query("SELECT * FROM local_songs WHERE isDuplicate = 0")
    fun getUniqueSongs(): Flow<List<LocalSong>>

    @Query("SELECT * FROM local_songs WHERE filePath = :filePath")
    suspend fun getSongByPath(filePath: String): LocalSong?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<LocalSong>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: LocalSong)

    @Update
    suspend fun updateSong(song: LocalSong)

    @Query("DELETE FROM local_songs WHERE filePath = :filePath")
    suspend fun deleteSongByPath(filePath: String)

    @Query("DELETE FROM local_songs")
    suspend fun clearAllSongs()

    // Playlist Queries
    @Query("SELECT * FROM playlist_songs WHERE playlistUrl = :playlistUrl")
    fun getPlaylistSongs(playlistUrl: String): Flow<List<PlaylistSong>>

    @Query("SELECT * FROM playlist_songs")
    fun getAllPlaylistSongs(): Flow<List<PlaylistSong>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSongs(songs: List<PlaylistSong>)

    @Query("DELETE FROM playlist_songs WHERE playlistUrl = :playlistUrl")
    suspend fun clearPlaylistSongs(playlistUrl: String)

    // Ignored Queries
    @Query("SELECT * FROM ignored_songs")
    fun getIgnoredSongs(): Flow<List<IgnoredSong>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIgnoredSong(ignored: IgnoredSong)

    @Query("DELETE FROM ignored_songs WHERE id = :id")
    suspend fun deleteIgnoredSong(id: String)
}
