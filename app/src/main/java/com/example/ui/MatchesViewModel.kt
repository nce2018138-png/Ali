package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.M3uPlaylistParser
import com.example.data.PreferencesRepository
import com.example.data.YallaShootScraper
import com.example.model.ChannelGroup
import com.example.model.SportsChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StreamQuality(
    val label: String,
    val shortLabel: String,
    val targetHeight: Int,
    val maxWidth: Int,
    val maxHeight: Int,
) {
    AUTO("تلقائي (Auto)", "تلقائي", 0, Int.MAX_VALUE, Int.MAX_VALUE),
    P1080("1080p Full HD", "1080p", 1080, 1920, 1080),
    P720("720p HD", "720p", 720, 1280, 720),
    P420("420p SD", "420p", 420, 854, 480),
    P360("360p SD", "360p", 360, 640, 360),
    P240("240p", "240p", 240, 426, 240),
}

data class MatchesUiState(
    val showWelcomeScreen: Boolean = true,
    val channels: List<SportsChannel> = emptyList(),
    val selectedChannelGroup: ChannelGroup? = null,
    val channelSearchQuery: String = "",
    val m3uUrlInput: String = "",
    val isImportingM3u: Boolean = false,
    val m3uImportError: String? = null,
    val hasImportedChannels: Boolean = false,
    val activeChannelId: String? = "bein1",
    val selectedQuality: StreamQuality = StreamQuality.AUTO,
    val availableVideoHeights: List<Int> = emptyList(),
    val isPlaybackRequested: Boolean = false,
    val failedUrlsForCurrentItem: Set<String> = emptySet(),
    val customActiveTitle: String? = null,
    val customActiveUrl: String? = null,
    val isFullscreen: Boolean = false,
    val isFloatingPlayerActive: Boolean = false,
    val isFloatingPlayerExpanded: Boolean = false,
    val isFloatingPlayerLocked: Boolean = false,
    val isCropped: Boolean = false,
    val syncNotice: String? = null,
    val isSyncWarning: Boolean = false,
    val showCustomStreamDialog: Boolean = false,
    val showImportM3uUrlDialog: Boolean = false,
    val channelPendingUrlEdit: SportsChannel? = null,
    val dialogError: String? = null,
) {
    val activeChannel: SportsChannel?
        get() = activeChannelId?.let { id ->
            channels.firstOrNull { it.id == id } ?: channels.firstOrNull()
        }

    val activeStreamUrl: String?
        get() = customActiveUrl ?: activeChannel?.streamUrl

    val activeDisplayTitle: String?
        get() = customActiveTitle ?: activeChannel?.name

    val activeServerLabel: String?
        get() = when {
            activeChannel != null -> activeChannel?.groupLabel
            customActiveUrl != null -> "بث مباشر m3u8"
            else -> null
        }

    val filteredChannels: List<SportsChannel>
        get() {
            val query = channelSearchQuery.trim()
            return channels.filter { ch ->
                val groupOk = selectedChannelGroup == null || ch.group == selectedChannelGroup
                val searchOk = query.isEmpty() ||
                    ch.name.contains(query, ignoreCase = true) ||
                    ch.groupLabel.contains(query, ignoreCase = true)
                groupOk && searchOk
            }
        }
}

class MatchesViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val playlistFetcher = YallaShootScraper()

    private val _uiState = MutableStateFlow(MatchesUiState())
    val uiState: StateFlow<MatchesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.hasImportedPlaylistsFlow.collect { hasImported ->
                _uiState.update { it.copy(hasImportedChannels = hasImported) }
            }
        }
        viewModelScope.launch {
            prefsRepo.channelsFlow.collect { loadedChannels ->
                _uiState.update { state ->
                    val resolvedChannelId = when {
                        state.activeChannelId != null &&
                            loadedChannels.any { it.id == state.activeChannelId } -> state.activeChannelId
                        state.customActiveUrl == null ->
                            loadedChannels.firstOrNull { it.id == "bein1" }?.id
                                ?: loadedChannels.firstOrNull()?.id
                        else -> state.activeChannelId
                    }
                    state.copy(
                        channels = loadedChannels,
                        activeChannelId = resolvedChannelId,
                    )
                }
            }
        }
    }

    fun enterApp() {
        _uiState.update { it.copy(showWelcomeScreen = false) }
    }

    fun openWelcomeScreen() {
        _uiState.update {
            it.copy(
                showWelcomeScreen = true,
                isFullscreen = false,
                isFloatingPlayerActive = false,
            )
        }
    }

    fun selectChannelGroup(group: ChannelGroup?) {
        _uiState.update { it.copy(selectedChannelGroup = group) }
    }

    fun onChannelSearchChange(query: String) {
        _uiState.update { it.copy(channelSearchQuery = query) }
    }

    fun onM3uUrlInputChange(url: String) {
        _uiState.update { it.copy(m3uUrlInput = url, m3uImportError = null) }
    }

    fun submitInlineM3uUrl() {
        val rawUrl = _uiState.value.m3uUrlInput.trim()
        if (!isValidHttpUrl(rawUrl)) {
            _uiState.update {
                it.copy(m3uImportError = "يجب أن يبدأ رابط القائمة بـ http:// أو https://")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingM3u = true, m3uImportError = null) }
            val result = playlistFetcher.fetchRemotePlaylist(rawUrl)
            result.fold(
                onSuccess = { text ->
                    val normalizedM3u = prepareImportableM3u(text, rawUrl)
                    val parsed = M3uPlaylistParser.parse(normalizedM3u)
                    if (parsed.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isImportingM3u = false,
                                m3uImportError = "الرابط لا يحتوي على قنوات M3U صالحة",
                            )
                        }
                    } else {
                        prefsRepo.appendImportedM3u(normalizedM3u)
                        _uiState.update {
                            it.copy(
                                isImportingM3u = false,
                                m3uUrlInput = "",
                                m3uImportError = null,
                                syncNotice = "تمت إضافة ${parsed.size} قناة من رابط M3U",
                                isSyncWarning = false,
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isImportingM3u = false,
                            m3uImportError = err.localizedMessage ?: "تعذر تحميل ملف M3U",
                        )
                    }
                },
            )
        }
    }

    fun clearImportedChannels() {
        viewModelScope.launch {
            prefsRepo.clearImportedM3u()
            _uiState.update {
                it.copy(
                    selectedChannelGroup = null,
                    syncNotice = "تمت استعادة قائمة قنوات بي إن سبورت الأصلية",
                    isSyncWarning = false,
                )
            }
        }
    }

    fun requestPlayback() {
        _uiState.update {
            it.copy(
                isPlaybackRequested = true,
                failedUrlsForCurrentItem = emptySet(),
            )
        }
    }

    fun playBein1Quick() {
        val bein1 = _uiState.value.channels.firstOrNull {
            it.id == "bein1" || it.name.equals("beIN SPORTS 1", ignoreCase = true)
        } ?: _uiState.value.channels.firstOrNull() ?: return
        selectChannel(bein1)
    }

    fun selectChannel(channel: SportsChannel) {
        if (!channel.hasPlayableStream) {
            _uiState.update {
                it.copy(
                    channelPendingUrlEdit = channel,
                    dialogError = null,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                activeChannelId = channel.id,
                customActiveUrl = null,
                customActiveTitle = null,
                isPlaybackRequested = true,
                failedUrlsForCurrentItem = emptySet(),
            )
        }
    }

    fun openChannelUrlEditor(channel: SportsChannel) {
        _uiState.update { it.copy(channelPendingUrlEdit = channel, dialogError = null) }
    }

    fun dismissChannelUrlEditor() {
        _uiState.update { it.copy(channelPendingUrlEdit = null, dialogError = null) }
    }

    fun saveChannelStreamUrl(channel: SportsChannel, rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isNotEmpty() && !isValidHttpUrl(trimmed)) {
            _uiState.update { it.copy(dialogError = "يجب أن يبدأ الرابط بـ http:// أو https://") }
            return
        }
        viewModelScope.launch {
            prefsRepo.saveChannelStreamUrl(channel.id, trimmed)
            _uiState.update { state ->
                state.copy(
                    channelPendingUrlEdit = null,
                    dialogError = null,
                    activeChannelId = if (trimmed.isNotBlank()) channel.id else state.activeChannelId,
                    customActiveUrl = if (trimmed.isNotBlank()) null else state.customActiveUrl,
                    customActiveTitle = if (trimmed.isNotBlank()) null else state.customActiveTitle,
                    isPlaybackRequested = if (trimmed.isNotBlank()) true else state.isPlaybackRequested,
                    failedUrlsForCurrentItem = if (trimmed.isNotBlank()) emptySet() else state.failedUrlsForCurrentItem,
                )
            }
        }
    }

    fun selectStreamQuality(quality: StreamQuality) {
        _uiState.update { it.copy(selectedQuality = quality) }
    }

    fun updateAvailableVideoHeights(heights: List<Int>) {
        val cleaned = heights.filter { it > 0 }.distinct().sortedDescending()
        _uiState.update { state ->
            if (state.availableVideoHeights == cleaned) state
            else state.copy(availableVideoHeights = cleaned)
        }
    }

    fun handlePlaybackErrorAndTryFallback(): Boolean {
        val state = _uiState.value
        val currentUrl = state.activeStreamUrl
        val updatedFailed = if (currentUrl != null) {
            state.failedUrlsForCurrentItem + currentUrl
        } else {
            state.failedUrlsForCurrentItem
        }

        val channel = state.activeChannel
        if (channel != null) {
            val fallbackChannel = findFallbackChannel(channel, state.channels, updatedFailed)
            if (fallbackChannel != null) {
                _uiState.update {
                    it.copy(
                        activeChannelId = fallbackChannel.id,
                        failedUrlsForCurrentItem = updatedFailed,
                        syncNotice = "تعذر البث من المصدر الحالي، تم التحويل إلى ${fallbackChannel.name}",
                        isSyncWarning = true,
                    )
                }
                return true
            }
            _uiState.update { it.copy(failedUrlsForCurrentItem = updatedFailed) }
            return false
        }
        return false
    }

    fun openActiveStreamEditor() {
        val channel = _uiState.value.activeChannel
        if (channel != null) {
            openChannelUrlEditor(channel)
        } else {
            openCustomStreamDialog()
        }
    }

    fun toggleFullscreen() {
        _uiState.update {
            val nextFullscreen = !it.isFullscreen
            it.copy(
                isFullscreen = nextFullscreen,
                isFloatingPlayerActive = if (nextFullscreen) false else it.isFloatingPlayerActive,
            )
        }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update {
            it.copy(
                isFullscreen = fullscreen,
                isFloatingPlayerActive = if (fullscreen) false else it.isFloatingPlayerActive,
            )
        }
    }

    fun toggleFloatingPlayer() {
        _uiState.update {
            val nextActive = !it.isFloatingPlayerActive
            it.copy(
                isFloatingPlayerActive = nextActive,
                isFullscreen = if (nextActive) false else it.isFullscreen,
                isFloatingPlayerLocked = false,
            )
        }
    }

    fun setFloatingPlayerActive(active: Boolean) {
        _uiState.update {
            it.copy(
                isFloatingPlayerActive = active,
                isFullscreen = if (active) false else it.isFullscreen,
                isFloatingPlayerLocked = false,
            )
        }
    }

    fun toggleFloatingPlayerExpanded() {
        _uiState.update { it.copy(isFloatingPlayerExpanded = !it.isFloatingPlayerExpanded) }
    }

    fun toggleFloatingPlayerLocked() {
        _uiState.update { it.copy(isFloatingPlayerLocked = !it.isFloatingPlayerLocked) }
    }

    fun toggleCropMode() {
        _uiState.update { it.copy(isCropped = !it.isCropped) }
    }

    fun openCustomStreamDialog() {
        _uiState.update { it.copy(showCustomStreamDialog = true, dialogError = null) }
    }

    fun dismissCustomStreamDialog() {
        _uiState.update { it.copy(showCustomStreamDialog = false, dialogError = null) }
    }

    fun dismissImportM3uUrlDialog() {
        _uiState.update { it.copy(showImportM3uUrlDialog = false, dialogError = null) }
    }

    fun playCustomM3u8Stream(rawUrl: String, customTitle: String) {
        val trimmed = rawUrl.trim()
        if (!isValidHttpUrl(trimmed)) {
            _uiState.update {
                it.copy(dialogError = "يجب أن يبدأ الرابط بـ http:// أو https://")
            }
            return
        }

        val title = customTitle.trim().ifBlank { "بث مباشر مخصص m3u8" }
        _uiState.update { state ->
            state.copy(
                showWelcomeScreen = false,
                activeChannelId = null,
                customActiveUrl = trimmed,
                customActiveTitle = title,
                isPlaybackRequested = true,
                failedUrlsForCurrentItem = emptySet(),
                showCustomStreamDialog = false,
                dialogError = null,
            )
        }
    }

    fun importM3uFromUri(uri: Uri) {
        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            }
            if (content.isBlank()) {
                _uiState.update {
                    it.copy(syncNotice = "تعذر قراءة ملف M3U المحدد", isSyncWarning = true)
                }
                return@launch
            }
            val parsed = M3uPlaylistParser.parse(content)
            if (parsed.isEmpty()) {
                _uiState.update {
                    it.copy(syncNotice = "الملف لا يحتوي على قنوات M3U صالحة", isSyncWarning = true)
                }
                return@launch
            }
            prefsRepo.appendImportedM3u(content)
            _uiState.update {
                it.copy(
                    syncNotice = "تمت إضافة ${parsed.size} قناة من ملف M3U",
                    isSyncWarning = false,
                )
            }
        }
    }

    fun importM3uFromUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (!isValidHttpUrl(trimmed)) {
            _uiState.update { it.copy(dialogError = "يجب أن يبدأ رابط القائمة بـ http:// أو https://") }
            return
        }
        viewModelScope.launch {
            val result = playlistFetcher.fetchRemotePlaylist(trimmed)
            result.fold(
                onSuccess = { text ->
                    val normalizedM3u = prepareImportableM3u(text, trimmed)
                    val parsed = M3uPlaylistParser.parse(normalizedM3u)
                    if (parsed.isEmpty()) {
                        _uiState.update { it.copy(dialogError = "الرابط لا يحتوي على قنوات M3U صالحة") }
                    } else {
                        prefsRepo.appendImportedM3u(normalizedM3u)
                        _uiState.update {
                            it.copy(
                                showImportM3uUrlDialog = false,
                                dialogError = null,
                                syncNotice = "تمت إضافة ${parsed.size} قناة من القائمة",
                                isSyncWarning = false,
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(dialogError = err.localizedMessage ?: "تعذر تحميل ملف M3U")
                    }
                },
            )
        }
    }

    private fun prepareImportableM3u(rawText: String, sourceUrl: String): String {
        val existing = M3uPlaylistParser.parse(rawText)
        if (existing.isNotEmpty()) return rawText

        val looksLikeSingleHlsStream = rawText.contains("#EXT-X-", ignoreCase = true) ||
            sourceUrl.contains(".m3u8", ignoreCase = true) ||
            sourceUrl.contains(".ts", ignoreCase = true)
        if (!looksLikeSingleHlsStream) return rawText

        val derivedName = sourceUrl.substringAfterLast('/')
            .substringBefore('?')
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "قناة مضافة" }

        return "#EXTM3U\n#EXTINF:-1 group-title=\"قنوات مضافة\",$derivedName\n$sourceUrl"
    }

    private fun findFallbackChannel(
        failedChannel: SportsChannel,
        allChannels: List<SportsChannel>,
        excludedUrls: Set<String>,
    ): SportsChannel? {
        val numberMatch = Regex("""\b([1-9])\b""").find(failedChannel.name)?.groupValues?.get(1)
        val isBeinSports = failedChannel.name.contains("بي إن سبورت", ignoreCase = true) ||
            failedChannel.name.contains("bein sports", ignoreCase = true)

        if (isBeinSports && numberMatch != null) {
            return allChannels.firstOrNull { candidate ->
                candidate.id != failedChannel.id &&
                    candidate.hasPlayableStream &&
                    candidate.streamUrl !in excludedUrls &&
                    (candidate.name.contains("beIN SPORTS $numberMatch", ignoreCase = true) ||
                        candidate.name.contains("بي إن سبورت $numberMatch", ignoreCase = true))
            }
        }
        return null
    }

    private fun isValidHttpUrl(url: String): Boolean =
        url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
}
