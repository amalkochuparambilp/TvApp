package com.example.data.repository

import com.example.data.local.ChannelEntity
import com.example.data.local.IptvDao
import com.example.data.local.PlaylistEntity
import com.example.data.model.CategorySummary
import com.example.data.model.ChannelSortMode
import com.example.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val dao: IptvDao,
    val httpClient: OkHttpClient = defaultOkHttpClient(),
) {

    companion object {
        const val DEFAULT_PLAYLIST_NAME = "IPTV-ORG Global"
        const val DEFAULT_PLAYLIST_URL = "https://iptv-org.github.io/iptv/index.m3u"

        fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }

    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()

    fun observeCategories(playlistId: Long): Flow<List<CategorySummary>> =
        dao.observeCategories(playlistId)

    fun observeChannelCount(playlistId: Long): Flow<Int> =
        dao.observeChannelCount(playlistId)

    fun observeChannels(
        playlistId: Long,
        category: String,
        query: String,
        sortMode: ChannelSortMode,
        limit: Int = 500,
    ): Flow<List<ChannelEntity>> = dao.observeFilteredChannels(
        playlistId = playlistId,
        category = category,
        query = query.trim(),
        sortMode = sortMode.name,
        limit = limit,
    )

    fun observeFavorites(playlistId: Long): Flow<List<ChannelEntity>> =
        dao.observeFavoriteChannels(playlistId)

    fun observeRecent(playlistId: Long, limit: Int = 20): Flow<List<ChannelEntity>> =
        dao.observeRecentChannels(playlistId, limit)

    fun observeFeatured(playlistId: Long, limit: Int = 24): Flow<List<ChannelEntity>> =
        dao.observeFeaturedChannels(playlistId, limit)

    fun observeChannelsByGroup(
        playlistId: Long,
        groupTitle: String,
        limit: Int = 120,
    ): Flow<List<ChannelEntity>> = dao.observeChannelsByGroup(playlistId, groupTitle, limit)

    fun observeChannelById(channelId: Long): Flow<ChannelEntity?> =
        dao.observeChannelById(channelId)

    suspend fun getChannelById(channelId: Long): ChannelEntity? =
        dao.getChannelById(channelId)

    suspend fun ensureDefaultPlaylistSeeded(): PlaylistEntity = withContext(Dispatchers.IO) {
        val count = dao.getPlaylistCount()
        if (count == 0) {
            val id = dao.insertPlaylist(
                PlaylistEntity(
                    name = DEFAULT_PLAYLIST_NAME,
                    url = DEFAULT_PLAYLIST_URL,
                    isDefault = true,
                ),
            )
            PlaylistEntity(id = id, name = DEFAULT_PLAYLIST_NAME, url = DEFAULT_PLAYLIST_URL, isDefault = true)
        } else {
            dao.getPlaylistById(1L) ?: PlaylistEntity(
                id = 1L,
                name = DEFAULT_PLAYLIST_NAME,
                url = DEFAULT_PLAYLIST_URL,
                isDefault = true,
            )
        }
    }

    suspend fun addCustomPlaylist(name: String, url: String): Long = withContext(Dispatchers.IO) {
        dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                url = url.trim(),
                isDefault = false,
            ),
        )
    }

    suspend fun deleteCustomPlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deleteChannelsForPlaylist(playlistId)
        dao.deleteCustomPlaylist(playlistId)
    }

    suspend fun syncPlaylist(
        playlistId: Long,
        onStage: (String) -> Unit = {},
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val playlist = dao.getPlaylistById(playlistId)
                ?: error("Playlist not found")

            onStage("Downloading playlist…")
            val request = Request.Builder()
                .url(playlist.url)
                .header("User-Agent", "DevZoftTV/1.0 (Android; IPTV Player)")
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                error("Server returned HTTP ${response.code}")
            }

            val body = response.body ?: run {
                response.close()
                error("Empty playlist response")
            }

            val existingFavorites = dao.getFavoriteUrls(playlistId).toHashSet()
            val existingHistory = dao.getWatchHistory(playlistId).associateBy { it.streamUrl }

            onStage("Parsing live channels…")
            val (parsedChannels, categoryCount) = response.use {
                InputStreamReader(body.byteStream(), Charsets.UTF_8).use { reader ->
                    M3uParser.parse(
                        reader = reader,
                        playlistId = playlistId,
                        existingFavorites = existingFavorites,
                        existingHistory = existingHistory,
                    )
                }
            }

            if (parsedChannels.isEmpty()) {
                error("No playable stream URLs found in this playlist")
            }

            onStage("Caching ${parsedChannels.size} channels…")
            dao.replacePlaylistChannels(
                playlistId = playlistId,
                newChannels = parsedChannels,
                categoryCount = categoryCount,
                syncedAt = System.currentTimeMillis(),
            )

            parsedChannels.size
        }
    }

    suspend fun toggleFavorite(channelId: Long, currentFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            dao.setFavorite(channelId, !currentFavorite)
        }
    }

    suspend fun markWatched(channelId: Long) {
        withContext(Dispatchers.IO) {
            dao.markWatched(channelId, System.currentTimeMillis())
        }
    }

    suspend fun clearHistory(playlistId: Long) {
        withContext(Dispatchers.IO) {
            dao.clearHistory(playlistId)
        }
    }
}
