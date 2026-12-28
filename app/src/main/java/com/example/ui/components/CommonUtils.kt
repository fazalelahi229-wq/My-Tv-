package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.AppLanguage
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.ui.i18n.AppStrings

fun parseColorSafe(hex: String, fallback: Color = Color(0xFF2F80FF)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

fun categoryIcon(category: ChannelCategory): ImageVector = when (category) {
    ChannelCategory.ALL -> Icons.Rounded.Tv
    ChannelCategory.PAKISTANI_NEWS -> Icons.Rounded.Newspaper
    ChannelCategory.INTERNATIONAL_NEWS -> Icons.Rounded.Public
    ChannelCategory.SPORTS -> Icons.Rounded.SportsCricket
    ChannelCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    ChannelCategory.RELIGIOUS_EDUCATIONAL -> Icons.Rounded.AutoStories
    ChannelCategory.DOCUMENTARY -> Icons.Rounded.VideoLibrary
    ChannelCategory.KIDS -> Icons.Rounded.ChildCare
    ChannelCategory.WORLD_TELEVISION -> Icons.Rounded.LiveTv
}

fun shareChannel(context: Context, channel: Channel, strings: AppStrings) {
    val name = channel.displayName(strings.language)
    val link = channel.officialWebsiteUrl.ifBlank {
        if (channel.hasPlayableStream) channel.streamUrl else "https://play.google.com"
    }
    val message = String.format(strings.shareTemplate, name, link)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, name)
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, strings.share))
    }
}

fun openExternalWebsite(context: Context, url: String, strings: AppStrings) {
    val clean = url.trim()
    if (!clean.startsWith("https://", ignoreCase = true)) {
        Toast.makeText(context, strings.errorNoWebsite, Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, strings.websiteOpenFailed, Toast.LENGTH_SHORT).show()
    }
}

fun formatRelativeWatchTime(timestampMs: Long, language: AppLanguage): String {
    if (timestampMs <= 0L) return ""
    val diffMinutes = ((System.currentTimeMillis() - timestampMs) / 60_000L).coerceAtLeast(0L)
    return if (language == AppLanguage.URDU) {
        when {
            diffMinutes < 1 -> "ابھی"
            diffMinutes < 60 -> "$diffMinutes منٹ پہلے"
            diffMinutes < 1440 -> "${diffMinutes / 60} گھنٹے پہلے"
            else -> "${diffMinutes / 1440} دن پہلے"
        }
    } else {
        when {
            diffMinutes < 1 -> "Just now"
            diffMinutes < 60 -> "${diffMinutes}m ago"
            diffMinutes < 1440 -> "${diffMinutes / 60}h ago"
            else -> "${diffMinutes / 1440}d ago"
        }
    }
}
