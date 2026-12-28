package com.example.data.repository

import android.net.Uri
import com.example.data.local.ChannelDao
import com.example.data.local.DefaultChannels
import com.example.data.local.toEntity
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelRegion
import com.example.data.model.StreamAuthStatus
import com.example.data.model.StreamType
import com.example.data.model.StreamValidationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ChannelRepository(private val channelDao: ChannelDao) {

    val allChannels: Flow<List<Channel>> =
        channelDao.observeAllChannels().map { list -> list.map { it.toDomain() } }

    val favoriteChannels: Flow<List<Channel>> =
        channelDao.observeFavoriteChannels().map { list -> list.map { it.toDomain() } }

    val recentlyWatched: Flow<List<Channel>> =
        channelDao.observeRecentlyWatched().map { list -> list.map { it.toDomain() } }

    fun observeChannel(channelId: String): Flow<Channel?> =
        channelDao.observeChannelById(channelId).map { it?.toDomain() }

    suspend fun ensureSeeded() {
        channelDao.insertAllIgnore(DefaultChannels.list)
        for (defaultChannel in DefaultChannels.list) {
            val existing = channelDao.getChannelById(defaultChannel.id) ?: continue
            val needsDiscoverHls = defaultChannel.id == "discover_pakistan" &&
                existing.streamUrl.isBlank() &&
                defaultChannel.streamUrl.isNotBlank()
            val needsYouTubeBackfill = existing.youtubeLiveUrl.isBlank() ||
                (existing.youtubeChannelId.isBlank() && defaultChannel.youtubeChannelId.isNotBlank())

            if (needsDiscoverHls || needsYouTubeBackfill) {
                channelDao.updateChannel(
                    existing.copy(
                        streamUrl = if (needsDiscoverHls) defaultChannel.streamUrl else existing.streamUrl,
                        streamType = if (needsDiscoverHls) defaultChannel.streamType else existing.streamType,
                        authStatus = if (needsDiscoverHls) defaultChannel.authStatus else existing.authStatus,
                        authNoteEn = defaultChannel.authNoteEn,
                        authNoteUr = defaultChannel.authNoteUr,
                        isFeatured = existing.isFeatured || defaultChannel.isFeatured,
                        httpReferer = if (needsDiscoverHls) defaultChannel.httpReferer else existing.httpReferer,
                        sortOrder = if (needsDiscoverHls) defaultChannel.sortOrder else existing.sortOrder,
                        youtubeLiveUrl = existing.youtubeLiveUrl.ifBlank { defaultChannel.youtubeLiveUrl },
                        youtubeChannelId = existing.youtubeChannelId.ifBlank { defaultChannel.youtubeChannelId }
                    )
                )
            }
        }
    }

    suspend fun toggleFavorite(channelId: String, currentlyFavorite: Boolean) {
        channelDao.setFavorite(channelId, !currentlyFavorite)
    }

    suspend fun recordWatch(channelId: String) {
        channelDao.markWatched(channelId, System.currentTimeMillis())
    }

    suspend fun clearHistory() {
        channelDao.clearWatchHistory()
    }

    fun validateHttpsUrl(rawUrl: String, allowEmpty: Boolean = true): StreamValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return if (allowEmpty) {
                StreamValidationResult.EmptyAllowed
            } else {
                StreamValidationResult.Invalid(
                    reasonEn = "Please enter a valid HTTPS URL.",
                    reasonUr = "براہِ کرم درست HTTPS لنک درج کریں۔"
                )
            }
        }

        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
        val scheme = uri?.scheme?.lowercase()
        val host = uri?.host
        if (scheme != "https" || host.isNullOrBlank() || !host.contains(".")) {
            return StreamValidationResult.Invalid(
                reasonEn = "Only secure HTTPS URLs with a valid domain are allowed.",
                reasonUr = "صرف محفوظ اور درست HTTPS لنک قبول کیے جاتے ہیں۔"
            )
        }
        return StreamValidationResult.Valid
    }

    suspend fun updateChannelConfig(
        channelId: String,
        streamUrl: String,
        officialWebsiteUrl: String,
        streamType: StreamType,
        httpReferer: String,
        markAuthorized: Boolean,
        youtubeLiveUrl: String = "",
        youtubeChannelId: String = ""
    ): StreamValidationResult {
        val trimmedStream = streamUrl.trim()
        val trimmedWeb = officialWebsiteUrl.trim()
        val trimmedYt = youtubeLiveUrl.trim()
        val trimmedYtId = youtubeChannelId.trim()

        val streamCheck = validateHttpsUrl(trimmedStream, allowEmpty = true)
        if (streamCheck is StreamValidationResult.Invalid) return streamCheck

        val webCheck = validateHttpsUrl(trimmedWeb, allowEmpty = true)
        if (webCheck is StreamValidationResult.Invalid) return webCheck

        val ytCheck = validateHttpsUrl(trimmedYt, allowEmpty = true)
        if (ytCheck is StreamValidationResult.Invalid) return ytCheck

        val existing = channelDao.getChannelById(channelId) ?: return StreamValidationResult.Invalid(
            reasonEn = "Channel not found.",
            reasonUr = "چینل نہیں ملا۔"
        )

        val resolvedType = when {
            trimmedStream.isBlank() -> StreamType.NONE
            streamType == StreamType.NONE -> StreamType.detectFromUrl(trimmedStream)
            else -> streamType
        }

        val resolvedAuth = when {
            trimmedStream.isBlank() -> StreamAuthStatus.REQUIRES_AUTHORIZATION
            markAuthorized -> StreamAuthStatus.PUBLIC_AUTHORIZED
            else -> StreamAuthStatus.REQUIRES_AUTHORIZATION
        }

        val noteEn = when {
            trimmedStream.isNotBlank() && resolvedAuth == StreamAuthStatus.PUBLIC_AUTHORIZED ->
                "User-configured authorized ${resolvedType.label} stream URL."
            trimmedYt.isNotBlank() || trimmedYtId.isNotBlank() ->
                "Connected to official YouTube Live channel."
            else ->
                "Official direct HLS/DASH stream URL is not configured. Add an authorized stream URL or visit the official website."
        }
        val noteUr = when {
            trimmedStream.isNotBlank() && resolvedAuth == StreamAuthStatus.PUBLIC_AUTHORIZED ->
                "صارف کی جانب سے تصدیق شدہ ${resolvedType.label} سلسلہ۔"
            trimmedYt.isNotBlank() || trimmedYtId.isNotBlank() ->
                "سرکاری یوٹیوب لائیو چینل سے منسلک۔"
            else ->
                "براہِ راست HLS/DASH لنک درج نہیں ہے۔ مجاز لنک شامل کریں یا سرکاری ویب سائٹ کھولیں۔"
        }

        channelDao.updateChannel(
            existing.copy(
                streamUrl = trimmedStream,
                officialWebsiteUrl = trimmedWeb,
                streamType = resolvedType.key,
                authStatus = resolvedAuth.key,
                httpReferer = httpReferer.trim(),
                authNoteEn = noteEn,
                authNoteUr = noteUr,
                youtubeLiveUrl = trimmedYt,
                youtubeChannelId = trimmedYtId
            )
        )
        return StreamValidationResult.Valid
    }

    suspend fun addCustomChannel(
        nameEn: String,
        nameUr: String,
        shortCode: String,
        category: ChannelCategory,
        region: ChannelRegion,
        officialWebsiteUrl: String,
        streamUrl: String,
        streamType: StreamType,
        httpReferer: String,
        markAuthorized: Boolean,
        youtubeLiveUrl: String = "",
        youtubeChannelId: String = ""
    ): StreamValidationResult {
        if (nameEn.isBlank() && nameUr.isBlank()) {
            return StreamValidationResult.Invalid(
                reasonEn = "Enter a channel name in Urdu or English.",
                reasonUr = "چینل کا اردو یا انگریزی نام درج کریں۔"
            )
        }
        val trimmedStream = streamUrl.trim()
        val trimmedWeb = officialWebsiteUrl.trim()
        val trimmedYt = youtubeLiveUrl.trim()
        val trimmedYtId = youtubeChannelId.trim()

        val streamCheck = validateHttpsUrl(trimmedStream, allowEmpty = true)
        if (streamCheck is StreamValidationResult.Invalid) return streamCheck

        val webCheck = validateHttpsUrl(trimmedWeb, allowEmpty = true)
        if (webCheck is StreamValidationResult.Invalid) return webCheck

        val ytCheck = validateHttpsUrl(trimmedYt, allowEmpty = true)
        if (ytCheck is StreamValidationResult.Invalid) return ytCheck

        val resolvedEn = nameEn.trim().ifBlank { nameUr.trim() }
        val resolvedUr = nameUr.trim().ifBlank { nameEn.trim() }
        val code = shortCode.trim().uppercase().take(4).ifBlank {
            resolvedEn.filter { it.isLetterOrDigit() }.take(3).uppercase().ifBlank { "TV" }
        }
        val resolvedType = when {
            trimmedStream.isBlank() -> StreamType.NONE
            streamType == StreamType.NONE -> StreamType.detectFromUrl(trimmedStream)
            else -> streamType
        }
        val resolvedAuth = if (trimmedStream.isNotBlank() && markAuthorized) {
            StreamAuthStatus.PUBLIC_AUTHORIZED
        } else {
            StreamAuthStatus.REQUIRES_AUTHORIZATION
        }

        val newChannel = Channel(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            nameEn = resolvedEn,
            nameUr = resolvedUr,
            shortCode = code,
            brandColorHex = if (region == ChannelRegion.PAKISTAN) "#15803D" else "#2563EB",
            secondaryColorHex = "#0B172E",
            category = category,
            region = region,
            descriptionEn = "Custom configured channel entry.",
            descriptionUr = "صارف کا شامل کردہ چینل۔",
            officialWebsiteUrl = trimmedWeb,
            streamUrl = trimmedStream,
            streamType = resolvedType,
            authStatus = resolvedAuth,
            authNoteEn = when {
                resolvedAuth == StreamAuthStatus.PUBLIC_AUTHORIZED ->
                    "Custom verified ${resolvedType.label} stream."
                trimmedYt.isNotBlank() || trimmedYtId.isNotBlank() ->
                    "Custom channel connected to YouTube Live."
                else -> "Custom channel saved without an active authorized stream URL."
            },
            authNoteUr = when {
                resolvedAuth == StreamAuthStatus.PUBLIC_AUTHORIZED ->
                    "صارف کا شامل کردہ مجاز ${resolvedType.label} سلسلہ۔"
                trimmedYt.isNotBlank() || trimmedYtId.isNotBlank() ->
                    "صارف کا چینل یوٹیوب لائیو سے منسلک ہے۔"
                else -> "چینل محفوظ ہے مگر فعال مجاز اسٹریمنگ لنک موجود نہیں۔"
            },
            isFeatured = false,
            isFavorite = false,
            lastWatchedAt = 0L,
            watchCount = 0,
            isCustom = true,
            httpReferer = httpReferer.trim(),
            sortOrder = 100,
            youtubeLiveUrl = trimmedYt,
            youtubeChannelId = trimmedYtId
        )
        channelDao.upsertChannel(newChannel.toEntity())
        return StreamValidationResult.Valid
    }

    suspend fun deleteCustomChannel(channelId: String) {
        val channel = channelDao.getChannelById(channelId) ?: return
        if (channel.isCustom) {
            channelDao.deleteById(channelId)
        }
    }

    suspend fun resetDefaultChannel(channelId: String) {
        val defaultEntry = DefaultChannels.list.firstOrNull { it.id == channelId } ?: return
        val existing = channelDao.getChannelById(channelId)
        channelDao.upsertChannel(
            defaultEntry.copy(
                isFavorite = existing?.isFavorite ?: false,
                lastWatchedAt = existing?.lastWatchedAt ?: 0L,
                watchCount = existing?.watchCount ?: 0
            )
        )
    }
}
