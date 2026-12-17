package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.compose.ContentFrame
import com.example.R
import com.example.model.SportsChannel
import com.example.ui.components.AlooshWelcomeScreen
import com.example.ui.components.ChannelsSection
import com.example.ui.components.CustomStreamDialog
import com.example.ui.components.DeveloperSocialStrip
import com.example.ui.components.FloatingPlayerUiState
import com.example.ui.components.FloatingVideoPlayerOverlay
import com.example.ui.components.HlsVideoPlayer
import com.example.ui.components.PlayerDarkPalette
import com.example.ui.components.UrlInputDialog
import com.example.ui.theme.AlooshGradients
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.TrophyGold
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun KoraLiveScreen(
    viewModel: MatchesViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var reloadNonce by remember { mutableIntStateOf(0) }

    val m3uFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importM3uFromUri(uri)
        }
    }

    val exoPlayer = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setKeepPostFor302Redirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(15_000)
            .setUserAgent("Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36")
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "*/*",
                    "Connection" to "keep-alive",
                ),
            )

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
    }

    val activeUrl = state.activeStreamUrl
    var tracksRevision by remember { mutableIntStateOf(0) }
    var detectedVideoHeight by remember { mutableIntStateOf(0) }
    var detectedBitrateKbps by remember { mutableIntStateOf(0) }
    var lastUserSelectedQuality by remember { mutableStateOf(state.selectedQuality) }
    var floatingIsPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var floatingIsMuted by remember { mutableStateOf(exoPlayer.volume == 0f) }
    var floatingPositionMs by remember { mutableLongStateOf(0L) }
    var floatingDurationMs by remember { mutableLongStateOf(0L) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(state.isFloatingPlayerActive, exoPlayer) {
        while (state.isFloatingPlayerActive) {
            floatingIsPlaying = exoPlayer.isPlaying
            floatingIsMuted = exoPlayer.volume == 0f
            floatingPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            floatingDurationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(500L)
        }
    }

    val onQualityPicked: (StreamQuality) -> Unit = { quality ->
        viewModel.selectStreamQuality(quality)
        val heights = state.availableVideoHeights
        if (quality != StreamQuality.AUTO && heights.size == 1) {
            val onlyHeight = heights.first()
            if (abs(onlyHeight - quality.targetHeight) > 35) {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        "هذا البث متاح من المصدر بدقة ${onlyHeight}p فقط ولا تتوفر دقة ${quality.shortLabel} في هذا الرابط",
                    )
                }
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val trackListener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                tracksRevision++
                val heights = mutableListOf<Int>()
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_VIDEO) {
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            if (group.isTrackSupported(i) && format.height > 0) {
                                heights.add(format.height)
                            }
                            if (group.isTrackSelected(i)) {
                                if (format.height > 0) detectedVideoHeight = format.height
                                if (format.bitrate > 0) detectedBitrateKbps = format.bitrate / 1000
                            }
                        }
                    }
                }
                viewModel.updateAvailableVideoHeights(heights)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    detectedVideoHeight = videoSize.height
                }
            }
        }
        exoPlayer.addListener(trackListener)
        onDispose { exoPlayer.removeListener(trackListener) }
    }

    LaunchedEffect(activeUrl, state.isPlaybackRequested, reloadNonce) {
        if (state.isPlaybackRequested && !activeUrl.isNullOrBlank()) {
            detectedVideoHeight = 0
            detectedBitrateKbps = 0
            viewModel.updateAvailableVideoHeights(emptyList())
            val builder = MediaItem.Builder().setUri(activeUrl)
            if (activeUrl.contains(".m3u8", ignoreCase = true)) {
                builder.setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            exoPlayer.setMediaItem(builder.build())
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(state.selectedQuality, tracksRevision) {
        val videoCandidates = buildList {
            for (group in exoPlayer.currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_VIDEO) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        if (group.isTrackSupported(i) && format.height > 0) {
                            add(
                                VideoTrackCandidate(
                                    group = group,
                                    trackIndex = i,
                                    height = format.height,
                                    bitrate = format.bitrate,
                                ),
                            )
                        }
                    }
                }
            }
        }

        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)

        if (state.selectedQuality == StreamQuality.AUTO) {
            paramsBuilder
                .clearVideoSizeConstraints()
                .setForceLowestBitrate(false)
                .setForceHighestSupportedBitrate(false)
        } else {
            val matchedTrack = findBestVideoTrackForQuality(
                candidates = videoCandidates,
                quality = state.selectedQuality,
            )
            if (matchedTrack != null) {
                paramsBuilder.addOverride(
                    TrackSelectionOverride(
                        matchedTrack.group.mediaTrackGroup,
                        matchedTrack.trackIndex,
                    ),
                )
                if (matchedTrack.height <= state.selectedQuality.maxHeight) {
                    paramsBuilder.setMaxVideoSize(
                        state.selectedQuality.maxWidth,
                        state.selectedQuality.maxHeight,
                    )
                } else {
                    paramsBuilder.clearVideoSizeConstraints()
                }
                paramsBuilder
                    .setForceLowestBitrate(false)
                    .setForceHighestSupportedBitrate(false)
            } else {
                paramsBuilder
                    .setMaxVideoSize(
                        state.selectedQuality.maxWidth,
                        state.selectedQuality.maxHeight,
                    )
                    .setForceLowestBitrate(
                        state.selectedQuality == StreamQuality.P240 ||
                            state.selectedQuality == StreamQuality.P360,
                    )
                    .setForceHighestSupportedBitrate(state.selectedQuality == StreamQuality.P1080)
            }
        }

        val newParams = paramsBuilder.build()
        val qualityChangedByUser = state.selectedQuality != lastUserSelectedQuality
        lastUserSelectedQuality = state.selectedQuality

        if (newParams != exoPlayer.trackSelectionParameters) {
            exoPlayer.trackSelectionParameters = newParams
        }

        // Flush buffered segments immediately when switching quality on multi-track HLS streams
        if (qualityChangedByUser &&
            videoCandidates.distinctBy { it.height }.size > 1 &&
            (exoPlayer.playbackState == Player.STATE_READY || exoPlayer.playbackState == Player.STATE_BUFFERING)
        ) {
            if (exoPlayer.isCurrentMediaItemLive) {
                exoPlayer.seekToDefaultPosition()
            } else {
                exoPlayer.seekTo(exoPlayer.currentPosition)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        exoPlayer.pause()
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    BackHandler(enabled = state.isFullscreen) {
        viewModel.setFullscreen(false)
    }
    BackHandler(enabled = !state.isFullscreen && !state.showWelcomeScreen) {
        viewModel.openWelcomeScreen()
    }

    val activeChannel = state.activeChannel
    val isLiveStream = activeChannel != null || !activeUrl.isNullOrBlank()
    val streamFormatLabel = when {
        activeUrl.isNullOrBlank() -> "HLS"
        activeUrl.contains(".m3u8", ignoreCase = true) -> "HLS m3u8"
        activeUrl.contains(".ts", ignoreCase = true) -> "LIVE TS"
        else -> "بث مباشر"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (state.showWelcomeScreen) {
            AlooshWelcomeScreen(
                channelsCount = state.channels.size,
                onEnterChannels = viewModel::enterApp,
                onOpenCustomStream = viewModel::openCustomStreamDialog,
            )
        } else if (state.isFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                HlsVideoPlayer(
                    exoPlayer = exoPlayer,
                    displayTitle = state.activeDisplayTitle,
                    isLiveStream = isLiveStream,
                    activeServerLabel = state.activeServerLabel,
                    streamFormatLabel = streamFormatLabel,
                    selectedQuality = state.selectedQuality,
                    availableVideoHeights = state.availableVideoHeights,
                    isPlaybackRequested = state.isPlaybackRequested,
                    isFullscreen = true,
                    isCropped = state.isCropped,
                    onSelectQuality = onQualityPicked,
                    onStartPlayback = viewModel::requestPlayback,
                    onToggleFullscreen = viewModel::toggleFullscreen,
                    onToggleCrop = viewModel::toggleCropMode,
                    onRetryStream = { reloadNonce++ },
                    onAutoFallback = viewModel::handlePlaybackErrorAndTryFallback,
                    onEditStreamUrl = viewModel::openActiveStreamEditor,
                    onToggleFloatingPlayer = viewModel::toggleFloatingPlayer,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AlooshGradients.BackgroundMesh),
            ) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    PitchEmerald.copy(alpha = 0.16f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.05f),
                                radius = size.width * 0.85f,
                            ),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AuroraViolet.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.88f, size.height * 0.34f),
                                radius = size.width * 0.78f,
                            ),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    FloodlightCyan.copy(alpha = 0.10f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.32f, size.height * 0.90f),
                                radius = size.width * 0.80f,
                            ),
                        )
                    },
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TopBroadcastHeader(
                        channelsCount = state.channels.size,
                        onOpenWelcome = viewModel::openWelcomeScreen,
                        onOpenCustomStream = viewModel::openCustomStreamDialog,
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 760.dp

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.52f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PlayerSection(
                                        exoPlayer = exoPlayer,
                                        displayTitle = state.activeDisplayTitle,
                                        isLiveStream = isLiveStream,
                                        activeChannel = activeChannel,
                                        activeServerLabel = state.activeServerLabel,
                                        streamFormatLabel = streamFormatLabel,
                                        selectedQuality = state.selectedQuality,
                                        availableVideoHeights = state.availableVideoHeights,
                                        detectedVideoHeight = detectedVideoHeight,
                                        detectedBitrateKbps = detectedBitrateKbps,
                                        isPlaybackRequested = state.isPlaybackRequested,
                                        isFloatingPlayerActive = state.isFloatingPlayerActive,
                                        isCropped = state.isCropped,
                                        onSelectQuality = onQualityPicked,
                                        onStartPlayback = viewModel::requestPlayback,
                                        onToggleFullscreen = viewModel::toggleFullscreen,
                                        onToggleFloatingPlayer = viewModel::toggleFloatingPlayer,
                                        onToggleCrop = viewModel::toggleCropMode,
                                        onRetryStream = { reloadNonce++ },
                                        onAutoFallback = viewModel::handlePlaybackErrorAndTryFallback,
                                        onEditStreamUrl = viewModel::openActiveStreamEditor,
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(0.48f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    RightContentPane(
                                        state = state,
                                        viewModel = viewModel,
                                        onLaunchFilePicker = {
                                            m3uFilePicker.launch(
                                                arrayOf(
                                                    "audio/x-mpegurl",
                                                    "application/vnd.apple.mpegurl",
                                                    "text/plain",
                                                    "*/*",
                                                ),
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PlayerSection(
                                    exoPlayer = exoPlayer,
                                    displayTitle = state.activeDisplayTitle,
                                    isLiveStream = isLiveStream,
                                    activeChannel = activeChannel,
                                    activeServerLabel = state.activeServerLabel,
                                    streamFormatLabel = streamFormatLabel,
                                    selectedQuality = state.selectedQuality,
                                    availableVideoHeights = state.availableVideoHeights,
                                    detectedVideoHeight = detectedVideoHeight,
                                    detectedBitrateKbps = detectedBitrateKbps,
                                    isPlaybackRequested = state.isPlaybackRequested,
                                    isFloatingPlayerActive = state.isFloatingPlayerActive,
                                    isCropped = state.isCropped,
                                    onSelectQuality = onQualityPicked,
                                    onStartPlayback = viewModel::requestPlayback,
                                    onToggleFullscreen = viewModel::toggleFullscreen,
                                    onToggleFloatingPlayer = viewModel::toggleFloatingPlayer,
                                    onToggleCrop = viewModel::toggleCropMode,
                                    onRetryStream = { reloadNonce++ },
                                    onAutoFallback = viewModel::handlePlaybackErrorAndTryFallback,
                                    onEditStreamUrl = viewModel::openActiveStreamEditor,
                                )

                                RightContentPane(
                                    state = state,
                                    viewModel = viewModel,
                                    onLaunchFilePicker = {
                                        m3uFilePicker.launch(
                                            arrayOf(
                                                "audio/x-mpegurl",
                                                "application/vnd.apple.mpegurl",
                                                "text/plain",
                                                "*/*",
                                            ),
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            if (state.isFloatingPlayerActive) {
                val isLiveMedia = exoPlayer.isCurrentMediaItemLive || isLiveStream
                val floatingProgress = when {
                    isLiveMedia -> 1f
                    floatingDurationMs > 0L -> (floatingPositionMs.toFloat() / floatingDurationMs.toFloat()).coerceIn(0f, 1f)
                    else -> 0f
                }
                val floatingSubtitle = buildString {
                    if (detectedVideoHeight > 0) {
                        append("${detectedVideoHeight}p")
                    } else {
                        append(state.activeServerLabel ?: "بث مباشر")
                    }
                    if (detectedBitrateKbps > 0) {
                        append(" • ${(detectedBitrateKbps / 1000f).let { String.format("%.1f", it) }} Mbps")
                    }
                }
                FloatingVideoPlayerOverlay(
                    state = FloatingPlayerUiState(
                        title = state.activeDisplayTitle ?: stringResource(R.string.app_name),
                        subtitle = floatingSubtitle,
                        isLive = isLiveMedia,
                        isPlaying = state.isPlaybackRequested && floatingIsPlaying,
                        isMuted = floatingIsMuted,
                        isExpanded = state.isFloatingPlayerExpanded,
                        isLocked = state.isFloatingPlayerLocked,
                        progress = floatingProgress,
                        currentTimeText = formatDurationMmSs(floatingPositionMs),
                        totalTimeText = formatDurationMmSs(floatingDurationMs),
                        quality = state.selectedQuality,
                    ),
                    onPlayPauseToggle = {
                        if (!state.isPlaybackRequested) {
                            viewModel.requestPlayback()
                            floatingIsPlaying = true
                        } else if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                            floatingIsPlaying = false
                        } else {
                            exoPlayer.play()
                            floatingIsPlaying = true
                        }
                    },
                    onSeekForward = {
                        if (exoPlayer.isCurrentMediaItemLive) {
                            exoPlayer.seekToDefaultPosition()
                        } else {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                        }
                    },
                    onSeekBackward = {
                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                    },
                    onSeekTo = { ratio ->
                        val total = exoPlayer.duration
                        if (total > 0L) {
                            exoPlayer.seekTo((total * ratio).toLong())
                        } else if (exoPlayer.isCurrentMediaItemLive) {
                            exoPlayer.seekToDefaultPosition()
                        }
                    },
                    onMuteToggle = {
                        val nextMuted = exoPlayer.volume > 0f
                        exoPlayer.volume = if (nextMuted) 0f else 1f
                        floatingIsMuted = nextMuted
                    },
                    onExpandToggle = viewModel::toggleFloatingPlayerExpanded,
                    onLockToggle = viewModel::toggleFloatingPlayerLocked,
                    onQualityChange = onQualityPicked,
                    onDockToMainPlayer = { viewModel.setFloatingPlayerActive(false) },
                    onClose = { viewModel.setFloatingPlayerActive(false) },
                    videoSurfaceContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                        ) {
                            ContentFrame(
                                player = exoPlayer,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = if (state.isCropped) ContentScale.Crop else ContentScale.Fit,
                            )
                        }
                    },
                )
            }
            }
        }

        if (state.showCustomStreamDialog) {
            CustomStreamDialog(
                errorMessage = state.dialogError,
                onDismiss = viewModel::dismissCustomStreamDialog,
                onPlayStream = viewModel::playCustomM3u8Stream,
            )
        }

        if (state.showImportM3uUrlDialog) {
            UrlInputDialog(
                title = stringResource(R.string.import_m3u_url),
                subtitle = "أدخل رابط قائمة قنوات M3U لإضافتها إلى قائمة القنوات.",
                initialUrl = "",
                placeholderUrl = "https://example.com/channels.m3u",
                confirmLabel = "استيراد القائمة",
                errorMessage = state.dialogError,
                onDismiss = viewModel::dismissImportM3uUrlDialog,
                onConfirm = viewModel::importM3uFromUrl,
            )
        }

        state.channelPendingUrlEdit?.let { channel ->
            UrlInputDialog(
                title = channel.name,
                subtitle = "أدخل رابط البث المباشر بصيغة m3u8 الخاص بهذه القناة ليتم حفظه وتشغيله فوراً.",
                initialUrl = channel.streamUrl.orEmpty(),
                placeholderUrl = "https://example.com/live/stream.m3u8",
                confirmLabel = stringResource(R.string.save_link),
                errorMessage = state.dialogError,
                onDismiss = viewModel::dismissChannelUrlEditor,
                onConfirm = { url -> viewModel.saveChannelStreamUrl(channel, url) },
            )
        }
    }
}

@Composable
private fun RightContentPane(
    state: MatchesUiState,
    viewModel: MatchesViewModel,
    onLaunchFilePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!state.syncNotice.isNullOrBlank()) {
            SyncStatusBanner(
                notice = state.syncNotice,
                isWarning = state.isSyncWarning,
            )
        }

        ChannelsSection(
            channels = state.filteredChannels,
            allChannelsCount = state.channels.size,
            selectedGroup = state.selectedChannelGroup,
            searchQuery = state.channelSearchQuery,
            m3uUrlInput = state.m3uUrlInput,
            isImportingM3u = state.isImportingM3u,
            m3uImportError = state.m3uImportError,
            hasImportedChannels = state.hasImportedChannels,
            activeChannelId = state.activeChannelId,
            onPlayBein1Quick = viewModel::playBein1Quick,
            onM3uUrlInputChange = viewModel::onM3uUrlInputChange,
            onSubmitM3uUrl = viewModel::submitInlineM3uUrl,
            onImportM3uFile = onLaunchFilePicker,
            onClearImportedChannels = viewModel::clearImportedChannels,
            onSearchQueryChange = viewModel::onChannelSearchChange,
            onSelectGroup = viewModel::selectChannelGroup,
            onSelectChannel = viewModel::selectChannel,
            onEditChannelUrl = viewModel::openChannelUrlEditor,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

@Composable
private fun TopBroadcastHeader(
    channelsCount: Int,
    onOpenWelcome: () -> Unit,
    onOpenCustomStream: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(1.dp, AlooshGradients.GlassHairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AlooshGradients.GlassCardSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = onOpenWelcome,
                        shape = MaterialTheme.shapes.medium,
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, AlooshGradients.EmeraldCyanBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_welcome_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF0E2930),
                                            Color(0xFF141E3A),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LiveTv,
                                contentDescription = "واجهة التطبيق",
                                tint = PitchEmerald,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    @kotlin.OptIn(ExperimentalLayoutApi::class)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.White,
                                                PitchEmerald,
                                                FloodlightCyan,
                                            ),
                                        ),
                                    ),
                                    maxLines = 1,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(AlooshGradients.PrimaryCtaSubtle)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(PitchEmerald, CircleShape),
                                    )
                                    Text(
                                        text = "$channelsCount قناة",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PitchEmerald,
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onOpenWelcome,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_welcome_screen_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "الواجهة الرئيسية",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Surface(
                        onClick = onOpenCustomStream,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, AlooshGradients.EmeraldCyanBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_custom_m3u8_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .background(AlooshGradients.PrimaryCtaSubtle)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLink,
                                contentDescription = stringResource(R.string.custom_stream_button),
                                tint = PitchEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "m3u8",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            DeveloperSocialStrip(
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SyncStatusBanner(
    notice: String,
    isWarning: Boolean,
) {
    val bgBrush = if (isWarning) {
        AlooshGradients.AmberBadgeGradient
    } else {
        AlooshGradients.GlassCardSurface
    }
    val borderColor = if (isWarning) {
        TrophyGold.copy(alpha = 0.55f)
    } else {
        FloodlightCyan.copy(alpha = 0.45f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sync_status_banner"),
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = if (isWarning) TrophyGold else FloodlightCyan,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlayerSection(
    exoPlayer: ExoPlayer,
    displayTitle: String?,
    isLiveStream: Boolean,
    activeChannel: SportsChannel?,
    activeServerLabel: String?,
    streamFormatLabel: String,
    selectedQuality: StreamQuality,
    availableVideoHeights: List<Int>,
    detectedVideoHeight: Int,
    detectedBitrateKbps: Int,
    isPlaybackRequested: Boolean,
    isFloatingPlayerActive: Boolean,
    isCropped: Boolean,
    onSelectQuality: (StreamQuality) -> Unit,
    onStartPlayback: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleFloatingPlayer: () -> Unit,
    onToggleCrop: () -> Unit,
    onRetryStream: () -> Unit,
    onAutoFallback: () -> Boolean,
    onEditStreamUrl: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .shadow(
                    elevation = 18.dp,
                    shape = MaterialTheme.shapes.large,
                    ambientColor = PitchEmerald.copy(alpha = 0.25f),
                    spotColor = FloodlightCyan.copy(alpha = 0.25f),
                )
                .clip(MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(
                width = if (isFloatingPlayerActive || isPlaybackRequested) 1.5.dp else 1.dp,
                brush = if (isFloatingPlayerActive || isPlaybackRequested) {
                    AlooshGradients.EmeraldCyanBorder
                } else {
                    AlooshGradients.GlassHairlineBorder
                },
            ),
            color = if (isFloatingPlayerActive) PlayerDarkPalette.DeepObsidian else Color.Black,
        ) {
            if (isFloatingPlayerActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF070C17),
                                    Color(0xFF0D212D),
                                    Color(0xFF131936),
                                ),
                            ),
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(AlooshGradients.PrimaryCtaSubtle),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = null,
                                tint = PitchEmerald,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "البث يعمل الآن في المشغل العائم",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PlayerDarkPalette.TextPrimary,
                        )
                        Surface(
                            onClick = onToggleFloatingPlayer,
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("dock_from_floating_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(AlooshGradients.PrimaryCta)
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "إرجاع للمشغل الرئيسي",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
            } else {
                HlsVideoPlayer(
                    exoPlayer = exoPlayer,
                    displayTitle = displayTitle,
                    isLiveStream = isLiveStream,
                    activeServerLabel = activeServerLabel,
                    streamFormatLabel = streamFormatLabel,
                    selectedQuality = selectedQuality,
                    availableVideoHeights = availableVideoHeights,
                    isPlaybackRequested = isPlaybackRequested,
                    isFullscreen = false,
                    isCropped = isCropped,
                    onSelectQuality = onSelectQuality,
                    onStartPlayback = onStartPlayback,
                    onToggleFullscreen = onToggleFullscreen,
                    onToggleCrop = onToggleCrop,
                    onRetryStream = onRetryStream,
                    onAutoFallback = onAutoFallback,
                    onEditStreamUrl = onEditStreamUrl,
                    onToggleFloatingPlayer = onToggleFloatingPlayer,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = Color.Transparent,
            border = BorderStroke(1.dp, AlooshGradients.GlassHairlineBorder),
        ) {
            Column(
                modifier = Modifier
                    .background(AlooshGradients.GlassCardSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AlooshGradients.PrimaryCtaSubtle),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LiveTv,
                                contentDescription = null,
                                tint = PitchEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = displayTitle ?: stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val bitrateHint = if (detectedBitrateKbps > 0) {
                        " • ${(detectedBitrateKbps / 1000f).let { String.format("%.1f", it) }} Mbps"
                    } else {
                        ""
                    }
                    val liveQualityText = when {
                        detectedVideoHeight > 0 -> "الفعلي: ${detectedVideoHeight}p$bitrateHint"
                        else -> activeChannel?.groupLabel ?: streamFormatLabel
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, FloodlightCyan.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = liveQualityText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = FloodlightCyan,
                            maxLines = 1,
                            modifier = Modifier
                                .background(FloodlightCyan.copy(alpha = 0.12f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                // Real HLS resolution selector pills: Auto / 1080 / 720 / 420 / 360 / 240
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "الدقة:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StreamQuality.entries.forEach { quality ->
                        val isSelected = selectedQuality == quality
                        val isLowTier = quality in listOf(
                            StreamQuality.P420,
                            StreamQuality.P360,
                            StreamQuality.P240,
                        )
                        val pillBrush = when {
                            isSelected && isLowTier -> Brush.horizontalGradient(
                                listOf(TrophyGold, Color(0xFFFF8F00)),
                            )
                            isSelected -> AlooshGradients.PrimaryCta
                            else -> Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.05f),
                                    Color.White.copy(alpha = 0.03f),
                                ),
                            )
                        }
                        val pillBorder = when {
                            isSelected && isLowTier -> BorderStroke(1.dp, TrophyGold)
                            isSelected -> BorderStroke(1.dp, PitchEmerald)
                            else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                        }

                        Surface(
                            onClick = { onSelectQuality(quality) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            border = pillBorder,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_bar_quality_${quality.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(pillBrush)
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = quality.shortLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }

                if (availableVideoHeights.size == 1) {
                    Text(
                        text = "تنبيه: هذا الرابط يبث بدقة واحدة فقط (${availableVideoHeights.first()}p) من المصدر ولا يوفر دقات أقل.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrophyGold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (availableVideoHeights.size > 1) {
                    Text(
                        text = "الدقات المتوفرة في هذا البث: ${availableVideoHeights.joinToString(" • ") { "${it}p" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private data class VideoTrackCandidate(
    val group: Tracks.Group,
    val trackIndex: Int,
    val height: Int,
    val bitrate: Int,
)

private fun findBestVideoTrackForQuality(
    candidates: List<VideoTrackCandidate>,
    quality: StreamQuality,
): VideoTrackCandidate? {
    if (candidates.isEmpty() || quality == StreamQuality.AUTO) return null
    val target = quality.targetHeight

    // 1. Exact or near-exact match (within 15px)
    val exact = candidates
        .filter { abs(it.height - target) <= 15 }
        .maxByOrNull { it.bitrate }
    if (exact != null) return exact

    // 2. For 420p, standard HLS streams often encode 480p (or 400..480p)
    if (quality == StreamQuality.P420) {
        val sd480 = candidates
            .filter { it.height in 400..480 }
            .minByOrNull { abs(it.height - target) }
        if (sd480 != null) return sd480
    }

    // 3. Highest available track not exceeding target height
    val atOrBelow = candidates
        .filter { it.height <= target }
        .maxWithOrNull(compareBy<VideoTrackCandidate> { it.height }.thenBy { it.bitrate })
    if (atOrBelow != null) return atOrBelow

    // 4. Fallback to closest available track above target
    return candidates.minWithOrNull(compareBy<VideoTrackCandidate> { abs(it.height - target) }.thenBy { it.bitrate })
}

private fun formatDurationMmSs(durationMs: Long): String {
    if (durationMs <= 0L) return "00:00"
    val totalSeconds = durationMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%02d:%02d", minutes, seconds)
}


