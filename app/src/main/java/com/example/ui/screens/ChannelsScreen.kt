package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ChannelSortMode
import com.example.data.model.ChannelViewMode
import com.example.data.model.SyncState
import com.example.ui.components.CategoryChipRow
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelListRow
import com.example.ui.components.EmptyStateView
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ChannelsScreen(
    viewModel: MainViewModel,
    onPlayChannel: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val channels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalChannelCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    var showSortMenu by remember { mutableStateOf(false) }
    val isSyncing = syncState is SyncState.Syncing

    Column(modifier = modifier.fillMaxSize()) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedCategory.isEmpty()) "All Channels" else selectedCategory,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = if (isSyncing) {
                        (syncState as SyncState.Syncing).stage
                    } else {
                        "Showing ${channels.size} of %,d • Sort: ${sortMode.label}".format(totalCount)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("channels_sort_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = stringResource(R.string.cd_sort),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                    ) {
                        ChannelSortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = mode.label,
                                        color = if (mode == sortMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = {
                                    viewModel.setSortMode(mode)
                                    showSortMenu = false
                                },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        val next = if (prefs.channelViewMode == ChannelViewMode.LIST) {
                            ChannelViewMode.GRID
                        } else {
                            ChannelViewMode.LIST
                        }
                        viewModel.setViewMode(next)
                    },
                    modifier = Modifier.testTag("channels_view_mode_button"),
                ) {
                    Icon(
                        imageVector = if (prefs.channelViewMode == ChannelViewMode.LIST) {
                            Icons.Rounded.GridView
                        } else {
                            Icons.AutoMirrored.Rounded.ViewList
                        },
                        contentDescription = stringResource(R.string.cd_view_mode),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = { viewModel.syncActivePlaylist() },
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("channels_sync_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_sync),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Instant Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_channels_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.updateSearchQuery("") },
                        modifier = Modifier.testTag("channels_clear_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("channels_search_input"),
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Scrollable Category Filter Chips
        if (categories.isNotEmpty()) {
            CategoryChipRow(
                categories = categories,
                selectedCategory = selectedCategory,
                totalCount = totalCount,
                onSelectCategory = { viewModel.selectCategory(it) },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Channel Results (List or Adaptive Grid)
        when {
            channels.isEmpty() && isSyncing -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = (syncState as SyncState.Syncing).stage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            channels.isEmpty() && totalCount == 0 -> {
                EmptyStateView(
                    title = stringResource(R.string.empty_playlist_title),
                    description = stringResource(R.string.empty_playlist_desc),
                    ctaLabel = stringResource(R.string.sync_now),
                    onCtaClick = { viewModel.syncActivePlaylist() },
                )
            }

            channels.isEmpty() -> {
                EmptyStateView(
                    title = stringResource(R.string.empty_search_title),
                    description = stringResource(R.string.empty_search_desc),
                    ctaLabel = "Reset Filters",
                    onCtaClick = {
                        viewModel.updateSearchQuery("")
                        viewModel.selectCategory("")
                    },
                )
            }

            prefs.channelViewMode == ChannelViewMode.GRID -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(channels, key = { it.id }) { ch ->
                        ChannelGridCard(
                            channel = ch,
                            onClick = { onPlayChannel(ch.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(ch) },
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(channels, key = { it.id }) { ch ->
                        ChannelListRow(
                            channel = ch,
                            onClick = { onPlayChannel(ch.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(ch) },
                        )
                    }
                }
            }
        }
    }
}
