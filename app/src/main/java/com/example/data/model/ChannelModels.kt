package com.example.data.model

import androidx.annotation.Keep

@Keep
enum class AppLanguage(val code: String, val nativeName: String) {
    URDU("ur", "اردو"),
    ENGLISH("en", "English");

    val isRtl: Boolean get() = this == URDU

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: URDU
    }
}

@Keep
enum class ChannelCategory(val key: String) {
    ALL("all"),
    PAKISTANI_NEWS("pakistani_news"),
    INTERNATIONAL_NEWS("international_news"),
    SPORTS("sports"),
    ENTERTAINMENT("entertainment"),
    RELIGIOUS_EDUCATIONAL("religious_educational"),
    DOCUMENTARY("documentary"),
    KIDS("kids"),
    WORLD_TELEVISION("world_television");

    companion object {
        val browsingCategories: List<ChannelCategory> =
            entries.filter { it != ALL }

        fun fromKey(key: String?): ChannelCategory =
            entries.firstOrNull { it.key == key } ?: WORLD_TELEVISION
    }
}

@Keep
enum class ChannelRegion(val key: String) {
    PAKISTAN("pakistan"),
    INTERNATIONAL("international");

    companion object {
        fun fromKey(key: String?): ChannelRegion =
            entries.firstOrNull { it.key == key } ?: INTERNATIONAL
    }
}

@Keep
enum class StreamType(val key: String, val label: String) {
    HLS("hls", "HLS (.m3u8)"),
    DASH("dash", "DASH (.mpd)"),
    NONE("none", "Not Configured");

    companion object {
        fun fromKey(key: String?): StreamType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NONE

        fun detectFromUrl(url: String): StreamType {
            val clean = url.trim().lowercase()
            return when {
                clean.isBlank() -> NONE
                clean.contains(".mpd") -> DASH
                clean.contains(".m3u8") || clean.contains("hls") -> HLS
                else -> HLS
            }
        }
    }
}

@Keep
enum class StreamAuthStatus(val key: String) {
    PUBLIC_AUTHORIZED("public_authorized"),
    REQUIRES_AUTHORIZATION("requires_authorization"),
    UNCONFIGURED("unconfigured");

    companion object {
        fun fromKey(key: String?): StreamAuthStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UNCONFIGURED
    }
}

@Keep
enum class StreamQuality(
    val key: String,
    val maxVideoBitrate: Int,
    val maxWidth: Int,
    val maxHeight: Int
) {
    AUTO("auto", Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE),
    LOW_DATA("low", 600_000, 640, 360),
    STANDARD_480P("480p", 1_400_000, 854, 480),
    HD_720P("720p", 3_000_000, 1280, 720),
    FULL_HD_1080P("1080p", 6_500_000, 1920, 1080);

    companion object {
        fun fromKey(key: String?): StreamQuality =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

data class Channel(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val shortCode: String,
    val brandColorHex: String,
    val secondaryColorHex: String,
    val category: ChannelCategory,
    val region: ChannelRegion,
    val descriptionEn: String,
    val descriptionUr: String,
    val officialWebsiteUrl: String,
    val streamUrl: String,
    val streamType: StreamType,
    val authStatus: StreamAuthStatus,
    val authNoteEn: String,
    val authNoteUr: String,
    val isFeatured: Boolean,
    val isFavorite: Boolean,
    val lastWatchedAt: Long,
    val watchCount: Int,
    val isCustom: Boolean,
    val httpReferer: String,
    val sortOrder: Int,
    val youtubeLiveUrl: String = "",
    val youtubeChannelId: String = ""
) {
    val hasPlayableStream: Boolean
        get() = streamUrl.trim().startsWith("https://", ignoreCase = true) &&
            streamType != StreamType.NONE &&
            authStatus == StreamAuthStatus.PUBLIC_AUTHORIZED

    val hasYouTubeEmbed: Boolean
        get() = youtubeChannelId.trim().startsWith("UC") && youtubeChannelId.trim().length >= 16

    val hasYouTubeLive: Boolean
        get() = youtubeLiveUrl.trim().startsWith("https://", ignoreCase = true) || hasYouTubeEmbed

    val isWatchableNow: Boolean
        get() = hasPlayableStream || hasYouTubeLive

    val youtubeEmbedUrl: String
        get() = if (hasYouTubeEmbed) {
            "https://www.youtube.com/embed/live_stream?channel=${youtubeChannelId.trim()}&autoplay=1&playsinline=1&rel=0"
        } else ""

    val resolvedYouTubeOpenUrl: String
        get() = when {
            youtubeLiveUrl.trim().startsWith("https://", ignoreCase = true) -> youtubeLiveUrl.trim()
            hasYouTubeEmbed -> "https://www.youtube.com/channel/${youtubeChannelId.trim()}/live"
            else -> ""
        }

    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.URDU) nameUr else nameEn

    fun displayDescription(language: AppLanguage): String =
        if (language == AppLanguage.URDU) descriptionUr else descriptionEn

    fun displayAuthNote(language: AppLanguage): String =
        if (language == AppLanguage.URDU) authNoteUr else authNoteEn
}

data class UserPlaybackPreferences(
    val language: AppLanguage = AppLanguage.URDU,
    val streamQuality: StreamQuality = StreamQuality.AUTO,
    val defaultVolume: Float = 1.0f,
    val isMuted: Boolean = false,
    val autoPlayOnOpen: Boolean = true,
    val rememberLastChannel: Boolean = true,
    val lastChannelId: String = ""
)

sealed interface StreamValidationResult {
    data object Valid : StreamValidationResult
    data object EmptyAllowed : StreamValidationResult
    data class Invalid(val reasonEn: String, val reasonUr: String) : StreamValidationResult
}
