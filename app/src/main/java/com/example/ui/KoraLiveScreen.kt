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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.R
import com.example.model.SportsChannel
import com.example.ui.components.AlooshWelcomeScreen
import com.example.ui.components.ChannelsSection
import com.example.ui.components.CustomStreamDialog
import com.example.ui.components.DeveloperSocialStrip
import com.example.ui.components.HlsVideoPlayer
import com.example.ui.components.UrlInputDialog
import kotlin.math.abs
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
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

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
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            val glowColor = MaterialTheme.colorScheme.primary
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = 0.14f),
                                    glowColor.copy(alpha = 0f),
                                ),
                                center = Offset(size.width * 0.2f, size.height * 0.06f),
                                radius = size.width * 0.8f,
                            ),
                        )
                    },
                containerColor = MaterialTheme.colorScheme.background,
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
                                        isCropped = state.isCropped,
                                        onSelectQuality = onQualityPicked,
                                        onStartPlayback = viewModel::requestPlayback,
                                        onToggleFullscreen = viewModel::toggleFullscreen,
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
                                    isCropped = state.isCropped,
                                    onSelectQuality = onQualityPicked,
                                    onStartPlayback = viewModel::requestPlayback,
                                    onToggleFullscreen = viewModel::toggleFullscreen,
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("home_welcome_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LiveTv,
                            contentDescription = "واجهة التطبيق",
                            tint = MaterialTheme.colorScheme.primary,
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
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "$channelsCount قناة",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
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
                    )
                }

                FilledTonalButton(
                    onClick = onOpenCustomStream,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_custom_m3u8_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLink,
                        contentDescription = stringResource(R.string.custom_stream_button),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "m3u8",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        DeveloperSocialStrip(
            compact = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SyncStatusBanner(
    notice: String,
    isWarning: Boolean,
) {
    val bgColor = if (isWarning) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = if (isWarning) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sync_status_banner"),
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = if (isWarning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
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
    isCropped: Boolean,
    onSelectQuality: (StreamQuality) -> Unit,
    onStartPlayback: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleCrop: () -> Unit,
    onRetryStream: () -> Unit,
    onAutoFallback: () -> Boolean,
    onEditStreamUrl: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = Color.Black,
        ) {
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
                modifier = Modifier.fillMaxSize(),
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LiveTv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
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
                    Text(
                        text = liveQualityText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                    )
                }

                // Real HLS resolution selector chips: Auto / 1080 / 720 / 420 / 360 / 240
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
                        val isLowTier = quality in listOf(
                            StreamQuality.P420,
                            StreamQuality.P360,
                            StreamQuality.P240,
                        )
                        FilterChip(
                            selected = selectedQuality == quality,
                            onClick = { onSelectQuality(quality) },
                            label = {
                                Text(
                                    text = quality.shortLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isLowTier) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                selectedLabelColor = if (isLowTier) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_bar_quality_${quality.name.lowercase()}"),
                        )
                    }
                }

                if (availableVideoHeights.size == 1) {
                    Text(
                        text = "تنبيه: هذا الرابط يبث بدقة واحدة فقط (${availableVideoHeights.first()}p) من المصدر ولا يوفر دقات أقل.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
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


