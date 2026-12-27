package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.model.CategorySummary
import com.example.ui.theme.LocalBroadcastColors
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.abs

fun categoryIcon(category: String): ImageVector {
    return when {
        category.contains("news", true) -> Icons.Outlined.Newspaper
        category.contains("sport", true) -> Icons.Outlined.SportsSoccer
        category.contains("movie", true) || category.contains("classic", true) -> Icons.Outlined.Movie
        category.contains("music", true) -> Icons.Outlined.MusicNote
        category.contains("kid", true) || category.contains("animation", true) -> Icons.Outlined.ChildCare
        category.contains("doc", true) -> Icons.Outlined.Public
        category.contains("science", true) -> Icons.Outlined.Science
        category.contains("edu", true) -> Icons.Outlined.School
        category.contains("business", true) -> Icons.Outlined.Business
        category.contains("cook", true) || category.contains("food", true) -> Icons.Outlined.Restaurant
        category.contains("weather", true) -> Icons.Outlined.WbSunny
        category.contains("entertain", true) || category.contains("comedy", true) -> Icons.Outlined.ConfirmationNumber
        category.contains("lifestyle", true) -> Icons.Outlined.AutoAwesome
        else -> Icons.Outlined.LiveTv
    }
}

private val monogramPalette = listOf(
    Color(0xFF0E7490),
    Color(0xFF1D4ED8),
    Color(0xFF0F766E),
    Color(0xFF4338CA),
    Color(0xFFBE123C),
    Color(0xFF6D28D9),
    Color(0xFF047857),
    Color(0xFFB45309),
)

@Composable
fun ChannelLogoBox(
    name: String,
    logoUrl: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    var loadFailed by remember(logoUrl) { mutableStateOf(false) }
    val monogram = remember(name) {
        name.trim()
            .split(Regex("""[\s\-_]+"""))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "TV" }
    }
    val accentColor = remember(name) { monogramPalette[abs(name.hashCode()) % monogramPalette.size] }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (logoUrl.isBlank() || loadFailed) {
                    Brush.linearGradient(
                        listOf(accentColor, accentColor.copy(alpha = 0.55f)),
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                        ),
                    )
                },
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl.isNotBlank() && !loadFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(logoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "$name logo",
                contentScale = ContentScale.Fit,
                onError = { loadFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            )
        } else {
            Text(
                text = monogram,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LivePulseBadge(
    label: String = stringResource(R.string.live_badge),
    modifier: Modifier = Modifier,
) {
    val broadcast = LocalBroadcastColors.current
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = broadcast.liveContainer,
        border = BorderStroke(1.dp, broadcast.live.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(broadcast.live),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = broadcast.live,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun QualityBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    if (text.isBlank()) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(5.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun ChannelListRow(
    channel: ChannelEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
) {
    val broadcast = LocalBroadcastColors.current
    val borderColor = if (isPlaying) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_row_${channel.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isPlaying) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelLogoBox(
                name = channel.name,
                logoUrl = channel.logoUrl,
                size = 50.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (channel.qualityTag.isNotBlank()) {
                        QualityBadge(text = channel.qualityTag)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = channel.groupTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (channel.countryCode.isNotBlank()) {
                        Text(
                            text = "• ${channel.countryCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (channel.isGeoBlocked) {
                        Text(
                            text = "• GEO",
                            style = MaterialTheme.typography.labelSmall,
                            color = broadcast.live.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }
            }
            if (isPlaying) {
                LivePulseBadge(modifier = Modifier.padding(end = 4.dp))
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_btn_${channel.id}"),
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (channel.isFavorite) broadcast.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun ChannelGridCard(
    channel: ChannelEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val broadcast = LocalBroadcastColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_grid_card_${channel.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ChannelLogoBox(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    size = 64.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 6.dp, bottom = 2.dp),
                )
                if (channel.qualityTag.isNotBlank()) {
                    QualityBadge(
                        text = channel.qualityTag,
                        modifier = Modifier.align(Alignment.TopStart),
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("grid_fav_btn_${channel.id}"),
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (channel.isFavorite) broadcast.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = channel.groupTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryChipRow(
    categories: List<CategorySummary>,
    selectedCategory: String,
    totalCount: Int,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all_cat") {
            CategoryPill(
                label = stringResource(R.string.all_categories),
                count = totalCount,
                selected = selectedCategory.isEmpty(),
                icon = Icons.Outlined.LiveTv,
                onClick = { onSelectCategory("") },
                tag = "category_chip_all",
            )
        }
        items(categories.take(35), key = { it.category }) { item ->
            CategoryPill(
                label = item.category,
                count = item.count,
                selected = selectedCategory == item.category,
                icon = categoryIcon(item.category),
                onClick = { onSelectCategory(if (selectedCategory == item.category) "" else item.category) },
                tag = "category_chip_${item.category.lowercase().replace(' ', '_')}",
            )
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    count: Int,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (count > 0) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_channels_1798366799465)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = R.drawable.img_empty_channels_1798366799465,
            contentDescription = stringResource(R.string.cd_empty_illustration),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (ctaLabel != null && onCtaClick != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onCtaClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_cta"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
