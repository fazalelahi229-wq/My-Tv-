package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.model.AppLanguage
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelRegion
import com.example.data.model.StreamQuality
import com.example.data.model.StreamType
import com.example.data.model.StreamValidationResult
import com.example.data.model.UserPlaybackPreferences
import com.example.data.network.NetworkMonitor
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ChannelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ManagerFilter {
    ALL,
    AUTHORIZED,
    NEEDS_CONFIG,
    CUSTOM
}

data class MainUiState(
    val channels: List<Channel> = emptyList(),
    val featuredChannels: List<Channel> = emptyList(),
    val recentlyWatched: List<Channel> = emptyList(),
    val favoriteChannels: List<Channel> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ChannelCategory = ChannelCategory.ALL,
    val preferences: UserPlaybackPreferences = UserPlaybackPreferences(),
    val isOnline: Boolean = true,
    val pendingEditChannelId: String? = null
) {
    val filteredChannels: List<Channel>
        get() = channels.filter { channel ->
            val categoryMatch = selectedCategory == ChannelCategory.ALL ||
                channel.category == selectedCategory
            val q = searchQuery.trim()
            val queryMatch = q.isEmpty() ||
                channel.nameEn.contains(q, ignoreCase = true) ||
                channel.nameUr.contains(q, ignoreCase = true) ||
                channel.shortCode.contains(q, ignoreCase = true) ||
                channel.descriptionEn.contains(q, ignoreCase = true) ||
                channel.descriptionUr.contains(q, ignoreCase = true)
            categoryMatch && queryMatch
        }

    val pakistaniChannels: List<Channel>
        get() = filteredChannels.filter { it.region == ChannelRegion.PAKISTAN }

    val internationalChannels: List<Channel>
        get() = filteredChannels.filter { it.region == ChannelRegion.INTERNATIONAL }

    fun channelById(id: String?): Channel? =
        if (id.isNullOrBlank()) null else channels.firstOrNull { it.id == id }
}

class MainViewModel(
    private val channelRepository: ChannelRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(ChannelCategory.ALL)
    private val _pendingEditChannelId = MutableStateFlow<String?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            channelRepository.allChannels,
            channelRepository.recentlyWatched,
            channelRepository.favoriteChannels
        ) { all, recent, favs -> Triple(all, recent, favs) },
        combine(
            _searchQuery,
            _selectedCategory,
            _pendingEditChannelId
        ) { query, category, editId -> Triple(query, category, editId) },
        preferencesRepository.preferences,
        networkMonitor.isOnline
    ) { channelData, filterData, prefs, isOnline ->
        val (all, recent, favs) = channelData
        val (query, category, editId) = filterData
        val featured = all
            .filter { it.isFeatured || it.hasPlayableStream }
            .sortedByDescending { it.hasPlayableStream }
            .take(6)

        MainUiState(
            channels = all,
            featuredChannels = featured,
            recentlyWatched = recent,
            favoriteChannels = favs,
            searchQuery = query,
            selectedCategory = category,
            preferences = prefs,
            isOnline = isOnline,
            pendingEditChannelId = editId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            channelRepository.ensureSeeded()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ChannelCategory) {
        _selectedCategory.value = category
    }

    fun toggleFavorite(channel: Channel) {
        viewModelScope.launch {
            channelRepository.toggleFavorite(channel.id, channel.isFavorite)
        }
    }

    fun recordChannelOpened(channelId: String) {
        viewModelScope.launch {
            channelRepository.recordWatch(channelId)
            preferencesRepository.setLastChannelId(channelId)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            channelRepository.clearHistory()
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun toggleLanguage() {
        val current = uiState.value.preferences.language
        setLanguage(if (current == AppLanguage.URDU) AppLanguage.ENGLISH else AppLanguage.URDU)
    }

    fun setStreamQuality(quality: StreamQuality) {
        viewModelScope.launch {
            preferencesRepository.setStreamQuality(quality)
        }
    }

    fun setVolume(volume: Float) {
        viewModelScope.launch {
            preferencesRepository.setVolume(volume)
        }
    }

    fun setMuted(muted: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setMuted(muted)
        }
    }

    fun setAutoPlay(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoPlay(enabled)
        }
    }

    fun setRememberLastChannel(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRememberLastChannel(enabled)
        }
    }

    fun refreshConnectivity(): Boolean = networkMonitor.refresh()

    fun requestEditChannelInManager(channelId: String) {
        _pendingEditChannelId.value = channelId
    }

    fun consumePendingEditChannel() {
        _pendingEditChannelId.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    suspend fun saveChannelConfig(
        channelId: String,
        streamUrl: String,
        officialWebsiteUrl: String,
        streamType: StreamType,
        httpReferer: String,
        markAuthorized: Boolean,
        youtubeLiveUrl: String = "",
        youtubeChannelId: String = ""
    ): StreamValidationResult {
        return channelRepository.updateChannelConfig(
            channelId = channelId,
            streamUrl = streamUrl,
            officialWebsiteUrl = officialWebsiteUrl,
            streamType = streamType,
            httpReferer = httpReferer,
            markAuthorized = markAuthorized,
            youtubeLiveUrl = youtubeLiveUrl,
            youtubeChannelId = youtubeChannelId
        )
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
        return channelRepository.addCustomChannel(
            nameEn = nameEn,
            nameUr = nameUr,
            shortCode = shortCode,
            category = category,
            region = region,
            officialWebsiteUrl = officialWebsiteUrl,
            streamUrl = streamUrl,
            streamType = streamType,
            httpReferer = httpReferer,
            markAuthorized = markAuthorized,
            youtubeLiveUrl = youtubeLiveUrl,
            youtubeChannelId = youtubeChannelId
        )
    }

    fun deleteCustomChannel(channelId: String) {
        viewModelScope.launch {
            channelRepository.deleteCustomChannel(channelId)
        }
    }

    fun resetDefaultChannel(channelId: String) {
        viewModelScope.launch {
            channelRepository.resetDefaultChannel(channelId)
        }
    }

    fun showMessage(message: String) {
        _toastMessage.value = message
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                channelRepository = container.channelRepository,
                preferencesRepository = container.preferencesRepository,
                networkMonitor = container.networkMonitor
            ) as T
        }
    }
}
