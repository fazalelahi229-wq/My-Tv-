package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Channel
import com.example.data.model.StreamAuthStatus
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuthAmber
import com.example.ui.theme.AuthAmberContainer
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LiveRedContainer
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PakistanEmerald
import com.example.ui.theme.PakistanEmeraldContainer
import com.example.ui.theme.SignalCyan

@Composable
fun ChannelLogoBadge(
    channel: Channel,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val primary = parseColorSafe(channel.brandColorHex)
    val secondary = parseColorSafe(channel.secondaryColorHex, MaterialTheme.colorScheme.surface)
    val radius = (size.value * 0.28f).dp

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    colors = listOf(primary, secondary)
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.20f),
                shape = RoundedCornerShape(radius)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle top gloss highlight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.18f)
                        )
                    )
                )
        )
        Text(
            text = channel.shortCode,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (channel.shortCode.length >= 4) (size.value * 0.27f).sp else (size.value * 0.31f).sp,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun StreamStatusBadge(
    channel: Channel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isHlsLive = channel.hasPlayableStream
    val isYtLive = !isHlsLive && channel.hasYouTubeLive

    val bgColor = when {
        isHlsLive -> LiveRedContainer
        isYtLive -> Color(0xFF3B1218)
        channel.authStatus == StreamAuthStatus.REQUIRES_AUTHORIZATION -> AuthAmberContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        isHlsLive -> Color(0xFFFCA5A5)
        isYtLive -> Color(0xFFFFB4B4)
        channel.authStatus == StreamAuthStatus.REQUIRES_AUTHORIZATION -> AuthAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dotColor = when {
        isHlsLive || isYtLive -> LiveRed
        channel.authStatus == StreamAuthStatus.REQUIRES_AUTHORIZATION -> AuthAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = when {
        isHlsLive -> strings.liveBadge
        isYtLive -> strings.youtubeLiveBadge
        else -> strings.statusBadge(channel.authStatus, channel.hasPlayableStream)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.50f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isHlsLive || isYtLive) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(10.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConnectivityBanner(
    isOnline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    if (isOnline) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_banner"),
        shape = RoundedCornerShape(14.dp),
        color = AuthAmberContainer,
        border = BorderStroke(1.dp, AuthAmber.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = strings.offlineLabel,
                tint = AuthAmber,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = strings.offlineBanner,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AuthAmber.copy(alpha = 0.22f),
                modifier = Modifier
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 2.dp)
            ) {
                Text(
                    text = strings.retry,
                    style = MaterialTheme.typography.labelMedium,
                    color = AuthAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun ChannelGridCard(
    channel: Channel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val favTint by animateColorAsState(
        targetValue = if (channel.isFavorite) LiveRed else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "fav_tint"
    )
    val accent = parseColorSafe(channel.brandColorHex)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("channel_card_${channel.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (channel.isWatchableNow) {
                SignalCyan.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        tonalElevation = 2.dp
    ) {
        Box {
            // Subtle top corner color wash matching broadcaster identity
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    ChannelLogoBadge(channel = channel, size = 48.dp)
                    StreamStatusBadge(channel = channel)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = channel.displayName(strings.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = strings.categoryLabel(channel.category),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (channel.isWatchableNow) {
                                Icons.Rounded.PlayArrow
                            } else {
                                Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (channel.isWatchableNow) SignalCyan else AuthAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (channel.isWatchableNow) strings.watchNow else strings.openDetails,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (channel.isWatchableNow) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("favorite_button_${channel.id}")
                        ) {
                            Icon(
                                imageVector = if (channel.isFavorite) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = if (channel.isFavorite) {
                                    strings.favoriteRemove
                                } else {
                                    strings.favoriteAdd
                                },
                                tint = favTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.testTag("share_button_${channel.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.share,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompactChannelTile(
    channel: Channel,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier
            .width(154.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("recent_channel_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (channel.isWatchableNow) {
                PakistanEmerald.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelLogoBadge(channel = channel, size = 38.dp)
                if (channel.isWatchableNow) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PakistanEmeraldContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (channel.hasPlayableStream) strings.liveBadge else strings.youtubeLiveBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6EE7B7)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = channel.displayName(strings.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SignalCyan, MaterialTheme.colorScheme.primary)
                        )
                    )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = SignalCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}
