package com.myanmarsongs.player.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.myanmarsongs.player.core.data.local.entity.PlaylistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT * FROM playlists
        WHERE isAutoArtist = 0
        ORDER BY createdAt DESC, playlistId DESC
        """
    )
    fun observeAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query(
        """
        SELECT * FROM playlists
        WHERE isAutoArtist = 0
        ORDER BY createdAt DESC, playlistId DESC
        """
    )
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Query(
        """
        SELECT * FROM playlists
        WHERE playlistId = :playlistId
        """
    )
    suspend fun getPlaylist(playlistId: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query(
        """
        UPDATE playlists
        SET name = :name
        WHERE playlistId = :playlistId
        """
    )
    suspend fun renamePlaylist(playlistId: Long, name: String)

    @Query(
        """
        DELETE FROM playlists
        WHERE playlistId = :playlistId
        """
    )
    suspend fun deletePlaylist(playlistId: Long)
}
