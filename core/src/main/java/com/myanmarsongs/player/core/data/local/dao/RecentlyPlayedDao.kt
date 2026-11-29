package com.myanmarsongs.player.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.myanmarsongs.player.core.data.local.entity.RecentlyPlayedEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecentlyPlayedDao {

    @Query(
        """
        SELECT * FROM recently_played
        ORDER BY playedAt DESC
        LIMIT :limit
        """
    )
    abstract fun observeRecentlyPlayed(limit: Int): Flow<List<RecentlyPlayedEntity>>

    @Query(
        """
        SELECT * FROM recently_played
        ORDER BY playedAt DESC
        LIMIT :limit
        """
    )
    abstract suspend fun getRecentlyPlayed(limit: Int): List<RecentlyPlayedEntity>

    @Query(
        """
        SELECT * FROM recently_played
        WHERE audioId = :audioId
        """
    )
    abstract suspend fun getPlaybackRecord(audioId: Long): RecentlyPlayedEntity?

    @Query(
        """
        SELECT * FROM recently_played
        ORDER BY playedAt DESC
        LIMIT 1
        """
    )
    abstract suspend fun getLastPlayed(): RecentlyPlayedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun upsertPlaybackRecord(entry: RecentlyPlayedEntity)

    @Query(
        """
        DELETE FROM recently_played
        WHERE audioId NOT IN (
            SELECT audioId FROM recently_played
            ORDER BY playedAt DESC
            LIMIT :limit
        )
        """
    )
    protected abstract suspend fun trimHistory(limit: Int)

    @Transaction
    open suspend fun recordPlayback(audioId: Long, progressMs: Long = 0L, limit: Int = 100) {
        upsertPlaybackRecord(
            RecentlyPlayedEntity(
                audioId = audioId,
                playedAt = System.currentTimeMillis(),
                progressMs = progressMs
            )
        )

        trimHistory(limit)
    }

    @Query(
        """
        UPDATE recently_played
        SET progressMs = :progressMs
        WHERE audioId = :audioId
        """
    )
    abstract suspend fun updateProgress(audioId: Long, progressMs: Long)

    @Query(
        """
        DELETE FROM recently_played
        WHERE audioId = :audioId
        """
    )
    abstract suspend fun removePlaybackRecord(audioId: Long)

    @Query("DELETE FROM recently_played")
    abstract suspend fun clearHistory()
}
