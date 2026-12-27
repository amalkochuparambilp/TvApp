package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.CategorySummary
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    @Query("SELECT * FROM playlists ORDER BY isDefault DESC, id ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun getPlaylistCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId AND isDefault = 0")
    suspend fun deleteCustomPlaylist(playlistId: Long)

    @Query("UPDATE playlists SET channelCount = :channelCount, categoryCount = :categoryCount, lastSyncedAt = :syncedAt WHERE id = :playlistId")
    suspend fun updatePlaylistStats(
        playlistId: Long,
        channelCount: Int,
        categoryCount: Int,
        syncedAt: Long,
    )

    @Query(
        """
        SELECT groupTitle AS category, COUNT(*) AS count
        FROM channels
        WHERE playlistId = :playlistId
        GROUP BY groupTitle
        ORDER BY count DESC, groupTitle ASC
        """,
    )
    fun observeCategories(playlistId: Long): Flow<List<CategorySummary>>

    @Query("SELECT COUNT(*) FROM channels WHERE playlistId = :playlistId")
    fun observeChannelCount(playlistId: Long): Flow<Int>

    @Query(
        """
        SELECT * FROM channels
        WHERE playlistId = :playlistId
          AND (:category = '' OR groupTitle = :category)
          AND (
            :query = ''
            OR name LIKE '%' || :query || '%'
            OR groupTitle LIKE '%' || :query || '%'
            OR countryCode LIKE '%' || :query || '%'
          )
        ORDER BY
          CASE WHEN :sortMode = 'FAVORITES_FIRST' THEN isFavorite ELSE 0 END DESC,
          CASE WHEN :sortMode = 'RECENT' THEN lastWatchedAt ELSE 0 END DESC,
          name COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun observeFilteredChannels(
        playlistId: Long,
        category: String,
        query: String,
        sortMode: String,
        limit: Int = 500,
    ): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE playlistId = :playlistId AND isFavorite = 1
        ORDER BY name COLLATE NOCASE ASC
        """,
    )
    fun observeFavoriteChannels(playlistId: Long): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE playlistId = :playlistId AND lastWatchedAt > 0
        ORDER BY lastWatchedAt DESC
        LIMIT :limit
        """,
    )
    fun observeRecentChannels(playlistId: Long, limit: Int = 20): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE playlistId = :playlistId
          AND logoUrl != ''
          AND isGeoBlocked = 0
        ORDER BY
          CASE
            WHEN groupTitle IN ('News', 'Sports', 'Movies', 'Entertainment', 'Music', 'Documentary', 'Science') THEN 0
            ELSE 1
          END ASC,
          watchCount DESC,
          CASE WHEN qualityTag IN ('4K', '1080p', 'FHD', 'HD', '720p') THEN 0 ELSE 1 END ASC,
          name COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun observeFeaturedChannels(playlistId: Long, limit: Int = 24): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE playlistId = :playlistId AND groupTitle = :groupTitle
        ORDER BY name COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun observeChannelsByGroup(
        playlistId: Long,
        groupTitle: String,
        limit: Int = 120,
    ): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    fun observeChannelById(channelId: Long): Flow<ChannelEntity?>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, isFavorite: Boolean)

    @Query("UPDATE channels SET lastWatchedAt = :watchedAt, watchCount = watchCount + 1 WHERE id = :channelId")
    suspend fun markWatched(channelId: Long, watchedAt: Long)

    @Query("UPDATE channels SET lastWatchedAt = 0, watchCount = 0 WHERE playlistId = :playlistId")
    suspend fun clearHistory(playlistId: Long)

    @Query("SELECT streamUrl FROM channels WHERE playlistId = :playlistId AND isFavorite = 1")
    suspend fun getFavoriteUrls(playlistId: Long): List<String>

    @Query("SELECT streamUrl, lastWatchedAt, watchCount FROM channels WHERE playlistId = :playlistId AND lastWatchedAt > 0")
    suspend fun getWatchHistory(playlistId: Long): List<ChannelHistorySnapshot>

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsForPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChannelsChunk(channels: List<ChannelEntity>)

    @Transaction
    suspend fun replacePlaylistChannels(
        playlistId: Long,
        newChannels: List<ChannelEntity>,
        categoryCount: Int,
        syncedAt: Long,
    ) {
        deleteChannelsForPlaylist(playlistId)
        newChannels.chunked(500).forEach { chunk ->
            insertChannelsChunk(chunk)
        }
        updatePlaylistStats(
            playlistId = playlistId,
            channelCount = newChannels.size,
            categoryCount = categoryCount,
            syncedAt = syncedAt,
        )
    }
}

data class ChannelHistorySnapshot(
    val streamUrl: String,
    val lastWatchedAt: Long,
    val watchCount: Int,
)
