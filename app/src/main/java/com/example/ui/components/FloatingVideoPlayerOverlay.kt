package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.StreamQuality
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// لوحة ألوان الثيم الداكن العصري (Modern Obsidian & Neon Emerald)
object PlayerDarkPalette {
    val DeepObsidian = Color(0xFF0A0D12)
    val GlassSurface = Color(0xCC141A23)
    val GlassBorder = Color(0x33FFFFFF)
    val AccentEmerald = Color(0xFF00E676)
    val AccentCyan = Color(0xFF00B0FF)
    val LiveBadgeRed = Color(0xFFFF1744)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TrackInactive = Color(0x40FFFFFF)
}

data class FloatingPlayerUiState(
    val title: String = "aloosh tv • بث مباشر",
    val subtitle: String = "مباشر الآن",
    val isLive: Boolean = true,
    val isPlaying: Boolean = true,
    val isMuted: Boolean = false,
    val isExpanded: Boolean = false,
    val isLocked: Boolean = false,
    val progress: Float = 1f,
    val currentTimeText: String = "00:00",
    val totalTimeText: String = "00:00",
    val quality: StreamQuality = StreamQuality.AUTO,
)

@Composable
fun FloatingVideoPlayerOverlay(
    state: FloatingPlayerUiState,
    onPlayPauseToggle: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekBackward: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onExpandToggle: () -> Unit,
    onLockToggle: () -> Unit,
    onQualityChange: (StreamQuality) -> Unit,
    onDockToMainPlayer: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    videoSurfaceContent: @Composable BoxScope.() -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsSoccer,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.size(64.dp),
            )
        }
    },
) {
    val density = LocalDensity.current
    var parentSize by remember { mutableStateOf(IntSize.Zero) }
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(160f) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showQualityMenu by remember { mutableStateOf(false) }

    // إخفاء أزرار التحكم تلقائياً بعد 3.5 ثوانٍ أثناء التشغيل
    LaunchedEffect(controlsVisible, state.isPlaying, state.isLocked, showQualityMenu) {
        if (controlsVisible && state.isPlaying && !state.isLocked && !showQualityMenu) {
            delay(3500L)
            controlsVisible = false
        }
    }

    val targetWidth by animateDpAsState(
        targetValue = if (state.isExpanded) 340.dp else 248.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "playerWidth",
    )
    val targetHeight by animateDpAsState(
        targetValue = if (state.isExpanded) 210.dp else 148.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "playerHeight",
    )

    // Physical LTR coordinates ensure drag gestures and snap-to-edge work symmetrically in RTL apps
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .onSizeChanged { parentSize = it }
                .testTag("floating_video_player_overlay"),
        ) {
            val playerWidthPx = with(density) { targetWidth.toPx() }
            val playerHeightPx = with(density) { targetHeight.toPx() }
            val edgeMarginPx = with(density) { 12.dp.toPx() }

            val maxX = (parentSize.width - playerWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val maxY = (parentSize.height - playerHeightPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)

            val clampedX = offsetX.coerceIn(edgeMarginPx, maxX)
            val clampedY = offsetY.coerceIn(edgeMarginPx, maxY)

            Box(
                modifier = Modifier
                    .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                    .size(width = targetWidth, height = targetHeight)
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = PlayerDarkPalette.AccentEmerald.copy(alpha = 0.25f),
                        spotColor = Color.Black,
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(PlayerDarkPalette.DeepObsidian)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                PlayerDarkPalette.AccentEmerald.copy(alpha = 0.65f),
                                PlayerDarkPalette.GlassBorder,
                                PlayerDarkPalette.AccentCyan.copy(alpha = 0.45f),
                            ),
                        ),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .pointerInput(state.isLocked, parentSize, playerWidthPx, playerHeightPx) {
                        detectDragGestures(
                            onDragEnd = {
                                val centerX = offsetX + playerWidthPx / 2f
                                val snapMaxX = (parentSize.width - playerWidthPx - edgeMarginPx)
                                    .coerceAtLeast(edgeMarginPx)
                                offsetX = if (centerX < parentSize.width / 2f) edgeMarginPx else snapMaxX
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            val dragMaxX = (parentSize.width - playerWidthPx - edgeMarginPx)
                                .coerceAtLeast(edgeMarginPx)
                            val dragMaxY = (parentSize.height - playerHeightPx - edgeMarginPx)
                                .coerceAtLeast(edgeMarginPx)
                            offsetX = (offsetX + dragAmount.x).coerceIn(edgeMarginPx, dragMaxX)
                            offsetY = (offsetY + dragAmount.y).coerceIn(edgeMarginPx, dragMaxY)
                        }
                    }
                    .pointerInput(state.isLocked) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = { tapOffset ->
                                if (!state.isLocked) {
                                    if (tapOffset.x < size.width / 2f) onSeekBackward()
                                    else onSeekForward()
                                }
                            },
                        )
                    }
                    .testTag("floating_player_card"),
            ) {
                // 1. طبقة عرض الفيديو الحية
                videoSurfaceContent()

                // 2. طبقة التدرج الداكن وأزرار التحكم المخصصة
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xCC06080B),
                                            Color(0x4D06080B),
                                            Color(0xE606080B),
                                        ),
                                    ),
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            if (state.isLocked) {
                                GlassIconButton(
                                    icon = Icons.Rounded.Lock,
                                    contentDescription = "فتح القفل",
                                    tint = PlayerDarkPalette.AccentEmerald,
                                    onClick = onLockToggle,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("floating_unlock_button"),
                                )
                            } else {
                                // الشريط العلوي: شارة البث المباشر + العنوان + إرجاع + قفل + تكبير + إغلاق
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (state.isLive) {
                                        LivePulseBadge()
                                    }
                                    Text(
                                        text = state.title,
                                        color = PlayerDarkPalette.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp),
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.PictureInPictureAlt,
                                        contentDescription = "إرجاع للمشغل الرئيسي",
                                        tint = PlayerDarkPalette.AccentCyan,
                                        onClick = onDockToMainPlayer,
                                        visualSize = 26.dp,
                                        modifier = Modifier.testTag("floating_dock_button"),
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.LockOpen,
                                        contentDescription = "قفل التحكم",
                                        onClick = onLockToggle,
                                        visualSize = 26.dp,
                                        modifier = Modifier.testTag("floating_lock_button"),
                                    )
                                    GlassIconButton(
                                        icon = if (state.isExpanded) {
                                            Icons.Rounded.CloseFullscreen
                                        } else {
                                            Icons.Rounded.OpenInFull
                                        },
                                        contentDescription = "تغيير الحجم",
                                        onClick = onExpandToggle,
                                        visualSize = 26.dp,
                                        modifier = Modifier.testTag("floating_expand_button"),
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.Close,
                                        contentDescription = "إغلاق المشغل",
                                        tint = Color(0xFFFF6B6B),
                                        onClick = onClose,
                                        visualSize = 26.dp,
                                        modifier = Modifier.testTag("floating_close_button"),
                                    )
                                }

                                // المنتصف: ترجيع 10ث + تشغيل/إيقاف متوهج + تقديم 10ث
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (state.isExpanded) 16.dp else 10.dp),
                                ) {
                                    GlassIconButton(
                                        icon = Icons.Rounded.Replay10,
                                        contentDescription = "رجوع 10 ثوان",
                                        onClick = onSeekBackward,
                                        visualSize = if (state.isExpanded) 38.dp else 32.dp,
                                        modifier = Modifier.testTag("floating_seek_back_button"),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(onClick = onPlayPauseToggle)
                                            .testTag("floating_play_pause_button"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = PlayerDarkPalette.AccentEmerald,
                                            shadowElevation = 10.dp,
                                            modifier = Modifier.size(if (state.isExpanded) 46.dp else 38.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (state.isPlaying) {
                                                        Icons.Rounded.Pause
                                                    } else {
                                                        Icons.Rounded.PlayArrow
                                                    },
                                                    contentDescription = "تشغيل أو إيقاف",
                                                    tint = PlayerDarkPalette.DeepObsidian,
                                                    modifier = Modifier.size(if (state.isExpanded) 26.dp else 22.dp),
                                                )
                                            }
                                        }
                                    }
                                    GlassIconButton(
                                        icon = Icons.Rounded.Forward10,
                                        contentDescription = "تقديم 10 ثوان",
                                        onClick = onSeekForward,
                                        visualSize = if (state.isExpanded) 38.dp else 32.dp,
                                        modifier = Modifier.testTag("floating_seek_forward_button"),
                                    )
                                }

                                // الشريط السفلي: شريط التقدم المخصص + الوقت + كتم الصوت + جودة البث
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    CustomNeonProgressBar(
                                        progress = state.progress,
                                        onSeek = onSeekTo,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = if (state.isLive) {
                                                state.subtitle
                                            } else {
                                                "${state.currentTimeText} / ${state.totalTimeText}"
                                            },
                                            color = PlayerDarkPalette.TextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Box {
                                                Box(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { showQualityMenu = !showQualityMenu }
                                                        .testTag("floating_quality_button"),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = PlayerDarkPalette.GlassSurface,
                                                        border = BorderStroke(
                                                            0.8.dp,
                                                            PlayerDarkPalette.GlassBorder,
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = state.quality.shortLabel,
                                                            color = PlayerDarkPalette.AccentCyan,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(
                                                                horizontal = 8.dp,
                                                                vertical = 3.dp,
                                                            ),
                                                        )
                                                    }
                                                }
                                                DropdownMenu(
                                                    expanded = showQualityMenu,
                                                    onDismissRequest = { showQualityMenu = false },
                                                    containerColor = PlayerDarkPalette.DeepObsidian,
                                                ) {
                                                    StreamQuality.entries.forEach { q ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = q.label,
                                                                    color = if (q == state.quality) {
                                                                        PlayerDarkPalette.AccentEmerald
                                                                    } else {
                                                                        PlayerDarkPalette.TextPrimary
                                                                    },
                                                                    fontSize = 12.sp,
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                if (q == state.quality) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Check,
                                                                        contentDescription = null,
                                                                        tint = PlayerDarkPalette.AccentEmerald,
                                                                    )
                                                                }
                                                            },
                                                            onClick = {
                                                                onQualityChange(q)
                                                                showQualityMenu = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                            GlassIconButton(
                                                icon = if (state.isMuted) {
                                                    Icons.AutoMirrored.Rounded.VolumeOff
                                                } else {
                                                    Icons.AutoMirrored.Rounded.VolumeUp
                                                },
                                                contentDescription = "كتم الصوت",
                                                tint = if (state.isMuted) Color(0xFFFF6B6B) else PlayerDarkPalette.TextPrimary,
                                                onClick = onMuteToggle,
                                                visualSize = 26.dp,
                                                modifier = Modifier.testTag("floating_mute_button"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PlayerDarkPalette.TextPrimary,
    visualSize: Dp = 30.dp,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = PlayerDarkPalette.GlassSurface,
            border = BorderStroke(0.8.dp, PlayerDarkPalette.GlassBorder),
            modifier = Modifier.size(visualSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(visualSize * 0.58f),
                )
            }
        }
    }
}

@Composable
private fun LivePulseBadge() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(PlayerDarkPalette.LiveBadgeRed.copy(alpha = 0.22f))
            .border(0.8.dp, PlayerDarkPalette.LiveBadgeRed, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(PlayerDarkPalette.LiveBadgeRed),
        )
        Text(
            text = "مباشر",
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun CustomNeonProgressBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "seekProgress",
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(14.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek(ratio)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(PlayerDarkPalette.TrackInactive),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(PlayerDarkPalette.AccentEmerald, PlayerDarkPalette.AccentCyan),
                        ),
                    ),
            )
        }
    }
}
