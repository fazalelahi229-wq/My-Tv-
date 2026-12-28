package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TvOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.ui.MainUiState
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.CompactChannelTile
import com.example.ui.components.ConnectivityBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StreamStatusBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatRelativeWatchTime
import com.example.ui.components.shareChannel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuthAmber
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.PakistanEmerald
import com.example.ui.theme.PakistanEmeraldContainer
import com.example.ui.theme.SignalCyan

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ChannelCategory) -> Unit,
    onOpenChannel: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    onToggleLanguage: () -> Unit,
    onRetryNetwork: () -> Unit,
    onOpenCategoriesTab: () -> Unit,
    onOpenFavoritesTab: () -> Unit,
    onVoiceCommand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isFiltering = uiState.searchQuery.isNotBlank() || uiState.selectedCategory != ChannelCategory.ALL

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_channel_grid")
        ) {
            // Top branded header
            item(span = { GridItemSpan(maxLineSpan) }) {
                HomeHeaderBar(
                    isOnline = uiState.isOnline,
                    language = uiState.preferences.language,
                    onToggleLanguage = onToggleLanguage
                )
            }

            // Offline status banner
            if (!uiState.isOnline) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ConnectivityBanner(
                        isOnline = false,
                        onRetry = onRetryNetwork
                    )
                }
            }

            // Search bar
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = strings.searchPlaceholder,
                            tint = SignalCyan
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.cancel
                                    )
                                }
                            }
                            IconButton(
                                onClick = onVoiceCommand,
                                modifier = Modifier.testTag("voice_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = strings.voiceCommandLabel,
                                    tint = SignalCyan
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = SignalCyan,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        cursorColor = SignalCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )
            }

            // Featured hero live banner (hidden while actively typing search query)
            if (!isFiltering && uiState.featuredChannels.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = strings.featuredTitle)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(
                                items = uiState.featuredChannels,
                                key = { "featured_${it.id}" }
                            ) { channel ->
                                FeaturedHeroCard(
                                    channel = channel,
                                    onClick = { onOpenChannel(channel) }
                                )
                            }
                        }
                    }
                }
            }

            // Category chips
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = strings.categoriesTitle,
                        actionLabel = strings.seeAll,
                        onAction = onOpenCategoriesTab
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(
                            items = ChannelCategory.entries,
                            key = { "cat_${it.key}" }
                        ) { category ->
                            val selected = uiState.selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(category) },
                                label = {
                                    Text(
                                        text = strings.categoryLabel(category),
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    iconColor = SignalCyan
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = SignalCyan.copy(alpha = 0.6f)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("category_chip_${category.key}")
                            )
                        }
                    }
                }
            }

            // Recently Watched strip
            if (!isFiltering && uiState.recentlyWatched.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = strings.recentlyWatchedTitle)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(
                                items = uiState.recentlyWatched,
                                key = { "recent_${it.id}" }
                            ) { channel ->
                                CompactChannelTile(
                                    channel = channel,
                                    subtitle = formatRelativeWatchTime(
                                        channel.lastWatchedAt,
                                        strings.language
                                    ).ifBlank { strings.categoryLabel(channel.category) },
                                    onClick = { onOpenChannel(channel) }
                                )
                            }
                        }
                    }
                }
            }

            // Favorite Channels strip
            if (!isFiltering && uiState.favoriteChannels.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = strings.favoritesTitle,
                            actionLabel = strings.seeAll,
                            onAction = onOpenFavoritesTab
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(
                                items = uiState.favoriteChannels,
                                key = { "fav_strip_${it.id}" }
                            ) { channel ->
                                CompactChannelTile(
                                    channel = channel,
                                    subtitle = strings.categoryLabel(channel.category),
                                    onClick = { onOpenChannel(channel) }
                                )
                            }
                        }
                    }
                }
            }

            // Empty search state
            if (uiState.filteredChannels.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyFilterCard(
                        title = strings.noSearchResults,
                        hint = strings.noSearchResultsHint
                    )
                }
            } else if (isFiltering) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        title = "${strings.categoryLabel(uiState.selectedCategory)} (${uiState.filteredChannels.size})"
                    )
                }
                items(
                    items = uiState.filteredChannels,
                    key = { it.id }
                ) { channel ->
                    ChannelGridCard(
                        channel = channel,
                        onClick = { onOpenChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        onShare = { shareChannel(context, channel, strings) }
                    )
                }
            } else {
                // International Live-Ready Channels section
                if (uiState.internationalChannels.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeader(
                            title = "${strings.internationalChannelsTitle} (${uiState.internationalChannels.size})"
                        )
                    }
                    items(
                        items = uiState.internationalChannels,
                        key = { "intl_${it.id}" }
                    ) { channel ->
                        ChannelGridCard(
                            channel = channel,
                            onClick = { onOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            onShare = { shareChannel(context, channel, strings) }
                        )
                    }
                }

                // Pakistani Channels section
                if (uiState.pakistaniChannels.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeader(
                            title = "${strings.pakistaniChannelsTitle} (${uiState.pakistaniChannels.size})"
                        )
                    }
                    items(
                        items = uiState.pakistaniChannels,
                        key = { "pk_${it.id}" }
                    ) { channel ->
                        ChannelGridCard(
                            channel = channel,
                            onClick = { onOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            onShare = { shareChannel(context, channel, strings) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderBar(
    isOnline: Boolean,
    language: AppLanguage,
    onToggleLanguage: () -> Unit
) {
    val strings = LocalAppStrings.current
    val previewLogo = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_pakistantv_logo_1798490409306)
    } else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            AsyncImage(
                model = R.drawable.ic_pakistantv_logo_1798490409306,
                contentDescription = strings.appTitle,
                placeholder = previewLogo,
                error = previewLogo,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SignalCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) PakistanEmerald else AuthAmber)
                    )
                    Text(
                        text = if (isOnline) strings.appSubtitle else strings.offlineLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Network status icon pill
            Surface(
                shape = CircleShape,
                color = if (isOnline) PakistanEmeraldContainer else Color(0xFF402B0B),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = if (isOnline) strings.onlineLabel else strings.offlineLabel,
                        tint = if (isOnline) Color(0xFF6EE7B7) else AuthAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Instant Urdu / English switcher
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleLanguage)
                    .testTag("language_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = strings.languageSection,
                        tint = SignalCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (language == AppLanguage.URDU) "EN" else "اردو",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroCard(
    channel: Channel,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_broadcast_1798490409445)
    } else null

    Surface(
        modifier = Modifier
            .width(304.dp)
            .height(172.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("featured_card_${channel.id}"),
        shape = RoundedCornerShape(22.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_hero_broadcast_1798490409445,
                contentDescription = null,
                placeholder = previewHero,
                error = previewHero,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Deep navy readability gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                NavyVoid.copy(alpha = 0.35f),
                                NavyVoid.copy(alpha = 0.72f),
                                NavyVoid.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StreamStatusBadge(channel = channel)
                    Text(
                        text = strings.categoryLabel(channel.category),
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalCyan,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChannelLogoBadge(channel = channel, size = 50.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.displayName(strings.language),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = channel.displayDescription(strings.language),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD9F2),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (channel.hasPlayableStream) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color(0xFF1F365E)
                        },
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(
                        imageVector = if (channel.hasPlayableStream) {
                            Icons.Rounded.PlayArrow
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (channel.hasPlayableStream) strings.watchNow else strings.openDetails,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterCard(title: String, hint: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.TvOff,
                contentDescription = null,
                tint = SignalCyan,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
