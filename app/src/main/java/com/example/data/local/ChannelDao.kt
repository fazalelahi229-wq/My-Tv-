package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {

    @Query("SELECT * FROM channels ORDER BY sortOrder ASC, nameEn ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    fun observeChannelById(channelId: String): Flow<ChannelEntity?>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: String): ChannelEntity?

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY sortOrder ASC, nameEn ASC")
    fun observeFavoriteChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT 12")
    fun observeRecentlyWatched(): Flow<List<ChannelEntity>>

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Update
    suspend fun updateChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: String, isFavorite: Boolean)

    @Query(
        "UPDATE channels SET lastWatchedAt = :timestamp, watchCount = watchCount + 1 WHERE id = :channelId"
    )
    suspend fun markWatched(channelId: String, timestamp: Long)

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteById(channelId: String)

    @Query("UPDATE channels SET lastWatchedAt = 0 WHERE lastWatchedAt > 0")
    suspend fun clearWatchHistory()
}
