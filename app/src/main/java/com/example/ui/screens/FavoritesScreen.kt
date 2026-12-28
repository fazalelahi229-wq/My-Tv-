package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.ui.MainUiState
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.shareChannel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiveRed
import com.example.ui.theme.SignalCyan

@Composable
fun FavoritesScreen(
    uiState: MainUiState,
    onOpenChannel: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = strings.favoritesTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }

            if (uiState.favoriteChannels.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.FavoriteBorder,
                        iconTint = LiveRed,
                        title = strings.noFavoritesTitle,
                        hint = strings.noFavoritesHint
                    )
                }
            } else {
                items(
                    items = uiState.favoriteChannels,
                    key = { "fav_page_${it.id}" }
                ) { channel ->
                    ChannelGridCard(
                        channel = channel,
                        onClick = { onOpenChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        onShare = { shareChannel(context, channel, strings) }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(
                        title = strings.recentlyWatchedTitle,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.recentlyWatched.isNotEmpty()) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = strings.clearHistory,
                                tint = SignalCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.clearHistory,
                                color = SignalCyan,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.recentlyWatched.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.History,
                        iconTint = SignalCyan,
                        title = strings.noHistoryTitle,
                        hint = strings.noHistoryHint
                    )
                }
            } else {
                items(
                    items = uiState.recentlyWatched,
                    key = { "hist_page_${it.id}" }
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

@Composable
private fun EmptyStatePanel(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    hint: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
