package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PreferencesManager
import com.example.data.model.AppThemeMode
import com.example.data.model.AspectMode
import com.example.data.model.BufferProfile
import com.example.data.model.CategorySummary
import com.example.data.model.ChannelSortMode
import com.example.data.model.ChannelViewMode
import com.example.data.model.SyncState
import com.example.data.model.UserPreferences
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(
    val repository: IptvRepository,
    private val preferencesManager: PreferencesManager,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    private val activePlaylistId: StateFlow<Long> = preferences
        .map { it.activePlaylistId }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 1L,
        )

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val activePlaylist: StateFlow<PlaylistEntity?> = combine(playlists, activePlaylistId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val totalChannelCount: StateFlow<Int> = activePlaylistId
        .flatMapLatest { repository.observeChannelCount(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val categories: StateFlow<List<CategorySummary>> = activePlaylistId
        .flatMapLatest { repository.observeCategories(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentChannels: StateFlow<List<ChannelEntity>> = activePlaylistId
        .flatMapLatest { repository.observeRecent(it, limit = 16) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val featuredChannels: StateFlow<List<ChannelEntity>> = activePlaylistId
        .flatMapLatest { repository.observeFeatured(it, limit = 24) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteChannels: StateFlow<List<ChannelEntity>> = activePlaylistId
        .flatMapLatest { repository.observeFavorites(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _sortMode = MutableStateFlow(ChannelSortMode.NAME_ASC)
    val sortMode: StateFlow<ChannelSortMode> = _sortMode.asStateFlow()

    private val _favoriteQuery = MutableStateFlow("")
    val favoriteQuery: StateFlow<String> = _favoriteQuery.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _currentChannelId = MutableStateFlow<Long?>(null)
    val currentChannelId: StateFlow<Long?> = _currentChannelId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val filteredChannels: StateFlow<List<ChannelEntity>> = combine(
        activePlaylistId,
        _selectedCategory,
        _searchQuery.debounce(160).distinctUntilChanged(),
        _sortMode,
    ) { playlistId, category, query, sort ->
        FilterParams(playlistId, category, query, sort)
    }.flatMapLatest { p ->
        repository.observeChannels(
            playlistId = p.playlistId,
            category = p.category,
            query = p.query,
            sortMode = p.sortMode,
            limit = 600,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredFavorites: StateFlow<List<ChannelEntity>> = combine(
        favoriteChannels,
        _favoriteQuery,
    ) { list, query ->
        val q = query.trim()
        if (q.isEmpty()) list
        else list.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.groupTitle.contains(q, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val defaultPlaylist = repository.ensureDefaultPlaylistSeeded()
            if (defaultPlaylist.channelCount == 0) {
                syncPlaylist(defaultPlaylist.id, defaultPlaylist.name)
            }
        }
    }

    fun updateSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun updateFavoriteQuery(value: String) {
        _favoriteQuery.value = value
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSortMode(mode: ChannelSortMode) {
        _sortMode.value = mode
    }

    fun setViewMode(mode: ChannelViewMode) {
        viewModelScope.launch {
            preferencesManager.setChannelViewMode(mode)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
        }
    }

    fun setBufferProfile(profile: BufferProfile) {
        viewModelScope.launch {
            preferencesManager.setBufferProfile(profile)
            _snackbarEvents.emit("Buffer profile set to ${profile.label}")
        }
    }

    fun setDefaultAspectMode(mode: AspectMode) {
        viewModelScope.launch {
            preferencesManager.setDefaultAspectMode(mode)
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setAutoReconnect(enabled)
        }
    }

    fun syncActivePlaylist() {
        val current = activePlaylist.value
        val targetId = current?.id ?: 1L
        val targetName = current?.name ?: IptvRepository.DEFAULT_PLAYLIST_NAME
        syncPlaylist(targetId, targetName)
    }

    fun syncPlaylist(playlistId: Long, playlistName: String) {
        if (_syncState.value is SyncState.Syncing) return
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing(playlistName, "Connecting…")
            val result = repository.syncPlaylist(playlistId) { stage ->
                _syncState.value = SyncState.Syncing(playlistName, stage)
            }
            result.onSuccess { count ->
                _syncState.value = SyncState.Success(playlistName, count)
                _snackbarEvents.emit("Synced $count live channels from $playlistName")
            }.onFailure { err ->
                val message = err.message ?: "Unable to sync playlist"
                _syncState.value = SyncState.Error(message)
                _snackbarEvents.emit("Sync failed: $message")
            }
        }
    }

    fun addAndSyncCustomPlaylist(name: String, url: String) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isBlank() || !(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://"))) {
            viewModelScope.launch {
                _snackbarEvents.emit("Enter a playlist name and valid http(s) M3U URL")
            }
            return
        }
        viewModelScope.launch {
            val newId = repository.addCustomPlaylist(cleanName, cleanUrl)
            preferencesManager.setActivePlaylistId(newId)
            _selectedCategory.value = ""
            syncPlaylist(newId, cleanName)
        }
    }

    fun switchPlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            preferencesManager.setActivePlaylistId(playlist.id)
            _selectedCategory.value = ""
            if (playlist.channelCount == 0) {
                syncPlaylist(playlist.id, playlist.name)
            } else {
                _snackbarEvents.emit("Switched to ${playlist.name}")
            }
        }
    }

    fun deleteCustomPlaylist(playlist: PlaylistEntity) {
        if (playlist.isDefault) return
        viewModelScope.launch {
            repository.deleteCustomPlaylist(playlist.id)
            if (activePlaylistId.value == playlist.id) {
                preferencesManager.setActivePlaylistId(1L)
                _selectedCategory.value = ""
            }
            _snackbarEvents.emit("Removed ${playlist.name}")
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(channel.id, channel.isFavorite)
        }
    }

    fun onChannelOpened(channelId: Long) {
        _currentChannelId.value = channelId
        viewModelScope.launch {
            repository.markWatched(channelId)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearHistory(activePlaylistId.value)
            _snackbarEvents.emit("Watch history cleared")
        }
    }

    private data class FilterParams(
        val playlistId: Long,
        val category: String,
        val query: String,
        val sortMode: ChannelSortMode,
    )

    companion object {
        fun factory(
            repository: IptvRepository,
            preferencesManager: PreferencesManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository, preferencesManager) as T
            }
        }
    }
}
