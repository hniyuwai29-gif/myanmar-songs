package com.myanmarsongs.player.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.myanmarsongs.player.core.data.local.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class FavoriteDao {

    @Query(
        """
        SELECT * FROM favorites
        ORDER BY addedAt DESC
        """
    )
    abstract fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query(
        """
        SELECT * FROM favorites
        ORDER BY addedAt DESC
        """
    )
    abstract suspend fun getFavorites(): List<FavoriteEntity>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM favorites
            WHERE audioId = :audioId
        )
        """
    )
    abstract fun observeIsFavorite(audioId: Long): Flow<Boolean>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM favorites
            WHERE audioId = :audioId
        )
        """
    )
    abstract suspend fun isFavorite(audioId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addFavorite(favorite: FavoriteEntity)

    @Query(
        """
        DELETE FROM favorites
        WHERE audioId = :audioId
        """
    )
    abstract suspend fun removeFavorite(audioId: Long)

    @Transaction
    open suspend fun toggleFavorite(audioId: Long) {
        if (isFavorite(audioId)) {
            removeFavorite(audioId)
        } else {
            addFavorite(FavoriteEntity(audioId = audioId))
        }
    }
}
