package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val isDefault: Boolean = false,
    val channelCount: Int = 0,
    val categoryCount: Int = 0,
    val lastSyncedAt: Long = 0L,
)

@Entity(
    tableName = "channels",
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["playlistId", "groupTitle"]),
        Index(value = ["playlistId", "isFavorite"]),
        Index(value = ["playlistId", "lastWatchedAt"]),
        Index(value = ["streamUrl"]),
    ],
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val tvgId: String = "",
    val name: String,
    val logoUrl: String = "",
    val groupTitle: String = "General",
    val streamUrl: String,
    val qualityTag: String = "",
    val isGeoBlocked: Boolean = false,
    val isNot247: Boolean = false,
    val countryCode: String = "",
    val language: String = "",
    val userAgent: String = "",
    val referrer: String = "",
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val watchCount: Int = 0,
)
