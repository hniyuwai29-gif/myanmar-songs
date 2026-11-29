package com.myanmarsongs.player.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.myanmarsongs.player.core.data.local.entity.PlaylistSongEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PlaylistSongDao {

    @Query(
        """
        SELECT * FROM playlist_songs
        WHERE playlistId = :playlistId
        ORDER BY position ASC
        """
    )
    abstract fun observePlaylistSongs(playlistId: Long): Flow<List<PlaylistSongEntity>>

    @Query(
        """
        SELECT * FROM playlist_songs
        WHERE playlistId = :playlistId
        ORDER BY position ASC
        """
    )
    abstract suspend fun getPlaylistSongs(playlistId: Long): List<PlaylistSongEntity>

    @Query(
        """
        SELECT COUNT(*) FROM playlist_songs
        WHERE playlistId = :playlistId
        """
    )
    abstract suspend fun observeSongCount(playlistId: Long): Int

    @Query(
        """
        SELECT COALESCE(MAX(position), -1)
        FROM playlist_songs
        WHERE playlistId = :playlistId
        """
    )
    abstract suspend fun getMaximumPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPlaylistSong(song: PlaylistSongEntity)

    @Transaction
    open suspend fun addSongToPlaylist(playlistId: Long, audioId: Long) {
        val position = getMaximumPosition(playlistId) + 1

        insertPlaylistSong(
            PlaylistSongEntity(
                playlistId = playlistId,
                audioId = audioId,
                position = position
            )
        )
    }

    @Query(
        """
        DELETE FROM playlist_songs
        WHERE playlistId = :playlistId AND audioId = :audioId
        """
    )
    abstract suspend fun removeSongFromPlaylist(playlistId: Long, audioId: Long)

    @Query(
        """
        DELETE FROM playlist_songs
        WHERE playlistId = :playlistId
        """
    )
    abstract suspend fun clearPlaylist(playlistId: Long)

    @Update
    abstract suspend fun updatePosition(song: PlaylistSongEntity)

    @Transaction
    open suspend fun reorderPlaylist(playlistId: Long, audioIdsInOrder: List<Long>) {
        val songs = getPlaylistSongs(playlistId)

        val byAudioId = songs.associateBy { it.audioId }

        audioIdsInOrder.forEachIndexed { index, audioId ->
            val song = byAudioId[audioId] ?: return@forEachIndexed

            if (song.position != index) {
                updatePosition(song.copy(position = index))
            }
        }
    }
}
