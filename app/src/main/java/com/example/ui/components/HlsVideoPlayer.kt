package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import com.example.R
import com.example.ui.StreamQuality
import com.example.ui.theme.AlooshGradients
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun HlsVideoPlayer(
    exoPlayer: ExoPlayer,
    displayTitle: String?,
    isLiveStream: Boolean,
    activeServerLabel: String?,
    streamFormatLabel: String,
    selectedQuality: StreamQuality,
    availableVideoHeights: List<Int> = emptyList(),
    isPlaybackRequested: Boolean,
    isFullscreen: Boolean,
    isCropped: Boolean,
    onSelectQuality: (StreamQuality) -> Unit,
    onStartPlayback: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleCrop: () -> Unit,
    onRetryStream: () -> Unit,
    onAutoFallback: () -> Boolean,
    onEditStreamUrl: () -> Unit,
    onToggleFloatingPlayer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var isBuffering by remember { mutableStateOf(exoPlayer.playbackState == Player.STATE_BUFFERING) }
    var playbackError by remember { mutableStateOf<PlaybackException?>(exoPlayer.playerError) }
    var isMuted by remember { mutableStateOf(exoPlayer.volume == 0f) }
    var controlsVisible by remember { mutableStateOf(true) }
    var qualityMenuExpanded by remember { mutableStateOf(false) }
    var detectedVideoHeight by remember { mutableIntStateOf(exoPlayer.videoSize.height) }
    val currentOnAutoFallback by rememberUpdatedState(onAutoFallback)

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                playbackError = null
                isBuffering = true
                detectedVideoHeight = 0
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    detectedVideoHeight = videoSize.height
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_VIDEO) {
                        for (i in 0 until group.length) {
                            if (group.isTrackSelected(i)) {
                                val h = group.getTrackFormat(i).height
                                if (h > 0) detectedVideoHeight = h
                            }
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (currentOnAutoFallback()) {
                    playbackError = null
                    isBuffering = true
                } else {
                    playbackError = error
                    isBuffering = false
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(controlsVisible, isPlaying, isBuffering, playbackError, qualityMenuExpanded) {
        if (controlsVisible && isPlaying && !isBuffering && playbackError == null && !qualityMenuExpanded) {
            delay(3500L)
            controlsVisible = false
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { onToggleCrop() },
                )
            }
            .testTag("hls_video_player"),
    ) {
        ContentFrame(
            player = exoPlayer,
            modifier = Modifier.fillMaxSize(),
            contentScale = if (isCropped) ContentScale.Crop else ContentScale.Fit,
            shutter = {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_stadium_hero_1797083788460),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.58f)),
                    )
                }
            },
        )

        // Buffering indicator
        if (isPlaybackRequested && isBuffering && playbackError == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    text = stringResource(R.string.buffering_stream),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        // Error overlay with retry and link edit
        if (isPlaybackRequested) playbackError?.let { error ->
            val errorDetail = formatPlaybackErrorMessage(error)
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
                    .testTag("player_error_overlay"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = stringResource(R.string.stream_error_title),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = stringResource(R.string.stream_error_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = errorDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                playbackError = null
                                onRetryStream()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("retry_stream_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.retry_stream))
                        }

                        OutlinedButton(
                            onClick = {
                                playbackError = null
                                onEditStreamUrl()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("error_edit_stream_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(text = stringResource(R.string.edit_stream_link))
                        }
                    }
                }
            }
        }

        // Controls overlay
        AnimatedVisibility(
            visible = !isPlaybackRequested || (controlsVisible && playbackError == null),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isLiveStream) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = Color.Transparent,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(AlooshGradients.LiveBadgeGradient)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(Color.White, CircleShape),
                                    )
                                    Text(
                                        text = stringResource(R.string.live_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayTitle ?: stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!activeServerLabel.isNullOrBlank()) {
                                Text(
                                    text = activeServerLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleCrop,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_aspect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = "تبديل مقاس العرض",
                            tint = Color.White,
                        )
                    }
                }

                // Center Play/Pause button when not buffering
                if (!isPlaybackRequested || !isBuffering) {
                    Surface(
                        onClick = {
                            if (!isPlaybackRequested) {
                                onStartPlayback()
                            } else if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                        },
                        shape = CircleShape,
                        color = Color(0xAA0B1220),
                        border = BorderStroke(1.4.dp, AlooshGradients.EmeraldCyanBorder),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(62.dp)
                            .testTag("play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaybackRequested && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaybackRequested && isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }

                // Bottom gradient bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                            ),
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = streamFormatLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }

                        // Quality selector (Auto / 1080p / 720p / 420p / 360p / 240p)
                        val activeQualityText = when {
                            detectedVideoHeight > 0 && selectedQuality == StreamQuality.AUTO ->
                                "تلقائي (${detectedVideoHeight}p)"
                            detectedVideoHeight > 0 -> "${detectedVideoHeight}p"
                            else -> selectedQuality.shortLabel
                        }
                        val isLowQuality = (detectedVideoHeight in 1..480) ||
                            (detectedVideoHeight == 0 && selectedQuality in listOf(StreamQuality.P420, StreamQuality.P360, StreamQuality.P240))
                        val qualityTint = if (isLowQuality) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }

                        Box {
                            Surface(
                                onClick = { qualityMenuExpanded = true },
                                shape = MaterialTheme.shapes.small,
                                color = qualityTint.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, qualityTint.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("quality_selector_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HighQuality,
                                        contentDescription = "دقة البث",
                                        tint = qualityTint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = activeQualityText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = qualityTint,
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = qualityMenuExpanded,
                                onDismissRequest = { qualityMenuExpanded = false },
                            ) {
                                StreamQuality.entries.forEach { quality ->
                                    val isAvailableInManifest = quality == StreamQuality.AUTO ||
                                        availableVideoHeights.isEmpty() ||
                                        availableVideoHeights.any { h ->
                                            when (quality) {
                                                StreamQuality.P1080 -> h >= 900
                                                StreamQuality.P720 -> h in 600..899
                                                StreamQuality.P420 -> h in 400..599
                                                StreamQuality.P360 -> h in 300..399
                                                StreamQuality.P240 -> h in 1..299
                                                StreamQuality.AUTO -> true
                                            }
                                        }
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(quality.label)
                                                if (!isAvailableInManifest) {
                                                    Text(
                                                        text = if (availableVideoHeights.size == 1) "(غير متوفر بالمصدر)" else "(أقرب متاح)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        },
                                        leadingIcon = {
                                            if (selectedQuality == quality) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        },
                                        onClick = {
                                            onSelectQuality(quality)
                                            qualityMenuExpanded = false
                                        },
                                        modifier = Modifier.testTag("quality_option_${quality.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else 1f
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mute_button"),
                        ) {
                            Icon(
                                imageVector = if (isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                                tint = Color.White,
                            )
                        }

                        IconButton(
                            onClick = onRetryStream,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reload_stream_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "تحديث البث",
                                tint = Color.White,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onToggleFloatingPlayer != null) {
                            IconButton(
                                onClick = onToggleFloatingPlayer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("floating_player_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = "تشغيل في نافذة عائمة",
                                    tint = Color.White,
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) {
                                    Icons.Rounded.FullscreenExit
                                } else {
                                    Icons.Rounded.Fullscreen
                                },
                                contentDescription = if (isFullscreen) {
                                    stringResource(R.string.fullscreen_exit)
                                } else {
                                    stringResource(R.string.fullscreen_enter)
                                },
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatPlaybackErrorMessage(error: PlaybackException): String {
    var cause: Throwable? = error.cause
    while (cause != null) {
        if (cause is HttpDataSource.InvalidResponseCodeException) {
            return when (cause.responseCode) {
                530 -> "خادم البث غير متاح حالياً من المصدر (HTTP 530)"
                403, 401 -> "تم رفض الوصول من خادم البث (HTTP ${cause.responseCode})"
                404 -> "رابط البث غير موجود على الخادم (HTTP 404)"
                else -> "خطأ من خادم البث (HTTP ${cause.responseCode})"
            }
        }
        if (cause is HttpDataSource.HttpDataSourceException) {
            return "تعذر الاتصال بخادم البث، تحقق من الإنترنت أو الرابط"
        }
        cause = cause.cause
    }
    return error.errorCodeName
}

