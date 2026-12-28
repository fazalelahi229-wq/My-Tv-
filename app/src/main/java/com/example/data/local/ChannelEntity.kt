package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelRegion
import com.example.data.model.StreamAuthStatus
import com.example.data.model.StreamType

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val nameEn: String,
    val nameUr: String,
    val shortCode: String,
    val brandColorHex: String,
    val secondaryColorHex: String,
    val category: String,
    val region: String,
    val descriptionEn: String,
    val descriptionUr: String,
    val officialWebsiteUrl: String,
    val streamUrl: String,
    val streamType: String,
    val authStatus: String,
    val authNoteEn: String,
    val authNoteUr: String,
    val isFeatured: Boolean,
    val isFavorite: Boolean,
    val lastWatchedAt: Long,
    val watchCount: Int,
    val isCustom: Boolean,
    val httpReferer: String,
    val sortOrder: Int,
    @ColumnInfo(defaultValue = "") val youtubeLiveUrl: String = "",
    @ColumnInfo(defaultValue = "") val youtubeChannelId: String = ""
) {
    fun toDomain(): Channel = Channel(
        id = id,
        nameEn = nameEn,
        nameUr = nameUr,
        shortCode = shortCode,
        brandColorHex = brandColorHex,
        secondaryColorHex = secondaryColorHex,
        category = ChannelCategory.fromKey(category),
        region = ChannelRegion.fromKey(region),
        descriptionEn = descriptionEn,
        descriptionUr = descriptionUr,
        officialWebsiteUrl = officialWebsiteUrl,
        streamUrl = streamUrl,
        streamType = StreamType.fromKey(streamType),
        authStatus = StreamAuthStatus.fromKey(authStatus),
        authNoteEn = authNoteEn,
        authNoteUr = authNoteUr,
        isFeatured = isFeatured,
        isFavorite = isFavorite,
        lastWatchedAt = lastWatchedAt,
        watchCount = watchCount,
        isCustom = isCustom,
        httpReferer = httpReferer,
        sortOrder = sortOrder,
        youtubeLiveUrl = youtubeLiveUrl,
        youtubeChannelId = youtubeChannelId
    )
}

fun Channel.toEntity(): ChannelEntity = ChannelEntity(
    id = id,
    nameEn = nameEn,
    nameUr = nameUr,
    shortCode = shortCode,
    brandColorHex = brandColorHex,
    secondaryColorHex = secondaryColorHex,
    category = category.key,
    region = region.key,
    descriptionEn = descriptionEn,
    descriptionUr = descriptionUr,
    officialWebsiteUrl = officialWebsiteUrl,
    streamUrl = streamUrl,
    streamType = streamType.key,
    authStatus = authStatus.key,
    authNoteEn = authNoteEn,
    authNoteUr = authNoteUr,
    isFeatured = isFeatured,
    isFavorite = isFavorite,
    lastWatchedAt = lastWatchedAt,
    watchCount = watchCount,
    isCustom = isCustom,
    httpReferer = httpReferer,
    sortOrder = sortOrder,
    youtubeLiveUrl = youtubeLiveUrl,
    youtubeChannelId = youtubeChannelId
)
