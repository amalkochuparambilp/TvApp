package com.example.data.model

enum class AppThemeMode(val label: String) {
    DARK("Broadcast Dark"),
    LIGHT("Studio Light"),
    SYSTEM("System Default"),
}

enum class BufferProfile(
    val label: String,
    val description: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int,
) {
    LOW_LATENCY(
        label = "Low Latency",
        description = "Fast channel zapping",
        minBufferMs = 5_000,
        maxBufferMs = 15_000,
        bufferForPlaybackMs = 1_000,
        bufferForPlaybackAfterRebufferMs = 2_000,
    ),
    BALANCED(
        label = "Balanced",
        description = "Recommended for most streams",
        minBufferMs = 15_000,
        maxBufferMs = 45_000,
        bufferForPlaybackMs = 2_000,
        bufferForPlaybackAfterRebufferMs = 4_000,
    ),
    STABILITY(
        label = "High Stability",
        description = "Smoother on weak connections",
        minBufferMs = 30_000,
        maxBufferMs = 90_000,
        bufferForPlaybackMs = 4_000,
        bufferForPlaybackAfterRebufferMs = 6_000,
    ),
}

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
}

enum class ChannelSortMode(val label: String) {
    NAME_ASC("A–Z"),
    RECENT("Recently Watched"),
    FAVORITES_FIRST("Favorites First"),
}

enum class ChannelViewMode {
    LIST,
    GRID,
}

data class CategorySummary(
    val category: String,
    val count: Int,
)

sealed interface SyncState {
    data object Idle : SyncState
    data class Syncing(val playlistName: String, val stage: String) : SyncState
    data class Success(val playlistName: String, val channelCount: Int) : SyncState
    data class Error(val message: String) : SyncState
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val bufferProfile: BufferProfile = BufferProfile.BALANCED,
    val defaultAspectMode: AspectMode = AspectMode.FIT,
    val autoReconnect: Boolean = true,
    val channelViewMode: ChannelViewMode = ChannelViewMode.LIST,
    val activePlaylistId: Long = 1L,
)

data class TrackOption(
    val id: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val trackType: Int,
    val label: String,
    val detail: String,
    val isSelected: Boolean,
)

data class StreamTelemetry(
    val resolution: String = "",
    val frameRate: String = "",
    val videoCodec: String = "",
    val audioInfo: String = "",
    val bitrate: String = "",
    val isLive: Boolean = true,
    val isBehindLive: Boolean = false,
)
